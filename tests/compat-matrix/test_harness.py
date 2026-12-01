"""Offline unit tests for the compatibility harness. No server or network is used."""

from __future__ import annotations

import argparse
import hashlib
import json
import re
import tempfile
import unittest
import zipfile
from pathlib import Path
from typing import Any, Dict, List, Optional

import harness


class FakeResponse:
    def __init__(self, body: bytes, status: int = 200, headers: Optional[Dict[str, str]] = None):
        self.body = body
        self.status = status
        self.headers = headers or {}
        self.offset = 0

    def __enter__(self) -> "FakeResponse":
        return self

    def __exit__(self, *args: Any) -> None:
        return None

    def read(self, size: int = -1) -> bytes:
        if size < 0:
            result = self.body[self.offset :]
            self.offset = len(self.body)
            return result
        result = self.body[self.offset : self.offset + size]
        self.offset += len(result)
        return result

    def getcode(self) -> int:
        return self.status


class FakeProcess:
    def __init__(self, exit_code: Optional[int] = None):
        self.returncode = exit_code

    def poll(self) -> Optional[int]:
        return self.returncode


class FakeStdin:
    def __init__(self) -> None:
        self.value = b""
        self.flushed = False

    def write(self, value: bytes) -> None:
        self.value += value

    def flush(self) -> None:
        self.flushed = True


class HarnessTest(unittest.TestCase):
    def test_conflicting_fixture_identity_is_canonical(self) -> None:
        self.assertEqual(harness.CONFLICT_PLUGIN_NAME, "DeployMCTestConflictingLibs")
        self.assertEqual(
            harness.DEFAULT_CONFLICT_JAR.name,
            "deploymc-test-conflicting-libs-1.0.0.jar",
        )

    def test_provision_token_stores_only_the_hash(self) -> None:
        with tempfile.TemporaryDirectory() as directory:
            token_dir = Path(directory) / "tokens.d"
            secret = harness.provision_token(token_dir, lambda _: b"a" * 32)

            self.assertTrue(secret.startswith("dmc_"))
            self.assertNotIn("=", secret)
            record_path = token_dir / "compat-harness.json"
            record = json.loads(record_path.read_text(encoding="utf-8"))
            self.assertEqual(set(record), {"id", "label", "owner", "secretHash"})
            self.assertEqual(record["id"], harness.SMOKE_TOKEN_ID)
            self.assertEqual(record["owner"], harness.SMOKE_OWNER)
            self.assertEqual(
                record["secretHash"], hashlib.sha256(secret.encode("utf-8")).hexdigest()
            )
            self.assertNotIn(secret, record_path.read_text(encoding="utf-8"))

    def test_resolve_build_uses_official_checksum(self) -> None:
        entry = {"project": "paper", "minecraftVersion": "26.3", "build": 256}
        builds = [
            {
                "id": 255,
                "channel": "STABLE",
                "downloads": {"server:default": {"checksums": {"sha256": "f" * 64}}},
            },
            {
                "id": 256,
                "channel": "STABLE",
                "downloads": {
                    "server:default": {
                        "checksums": {"sha256": "a" * 64},
                        "size": 12,
                        "url": "https://example.invalid/server.jar",
                    }
                },
            },
        ]

        build = harness.resolve_build(entry, lambda _: builds)

        self.assertEqual(build["sha256"], "a" * 64)
        self.assertEqual(build["id"], 256)

    def test_download_rejects_checksum_mismatch(self) -> None:
        payload = b"not the expected server"
        build = {
            "sha256": "0" * 64,
            "size": len(payload),
            "url": "https://example.invalid/server.jar",
        }

        with self.assertRaises(harness.HarnessError):
            harness.download_server(
                build, Path(tempfile.mkdtemp()), lambda _request, **_kwargs: FakeResponse(payload)
            )

    def test_wait_for_done_waits_for_the_signal(self) -> None:
        with tempfile.TemporaryDirectory() as directory:
            log = Path(directory) / "server.log"
            log.write_text("Preparing level\nLoading DeployMC\nDone (2.345s)!\n", encoding="utf-8")

            harness.wait_for_done(log, FakeProcess(), timeout_seconds=1)

    def test_wait_for_done_fails_when_server_exits(self) -> None:
        with tempfile.TemporaryDirectory() as directory:
            log = Path(directory) / "server.log"
            log.write_text("No done signal\n", encoding="utf-8")

            with self.assertRaises(harness.HarnessError):
                harness.wait_for_done(log, FakeProcess(exit_code=1), timeout_seconds=1)

    def test_wait_for_log_observes_adapter_release(self) -> None:
        with tempfile.TemporaryDirectory() as directory:
            log = Path(directory) / "server.log"
            log.write_text("[INFO] " + harness.ADAPTER_RELEASED_LOG + "\n", encoding="utf-8")

            harness.wait_for_log(
                log,
                FakeProcess(),
                re.escape(harness.ADAPTER_RELEASED_LOG),
                timeout_seconds=1,
            )

    def test_send_console_command_writes_disable_command(self) -> None:
        stdin = FakeStdin()

        harness.send_console_command(stdin, harness.DISABLE_COMMAND)

        self.assertEqual(stdin.value, b"fixture-disable-deploymc\n")
        self.assertTrue(stdin.flushed)

    def test_inspect_compatibility_jars_detects_relocation(self) -> None:
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            deploy = root / "deploy.jar"
            conflict = root / "conflict.jar"
            with zipfile.ZipFile(deploy, "w") as archive:
                archive.writestr("io/github/woxlo1/deploymc/lib/netty/ByteBuf.class", b"x")
                archive.writestr("plugin.yml", b"name: DeployMC\n")
            with zipfile.ZipFile(conflict, "w") as archive:
                archive.writestr("io/netty/ByteBuf.class", b"y")

            evidence = harness.inspect_compatibility_jars(deploy, conflict)

            self.assertTrue(evidence["conflictingNettyBundled"])
            self.assertTrue(evidence["relocatedNettyBundled"])
            self.assertTrue(evidence["deployUnrelocatedNettyAbsent"])
            self.assertTrue(evidence["noNettyClassOverlap"])
            self.assertEqual(evidence["relocatedNettyClassCount"], 1)
            self.assertEqual(evidence["conflictingNettyClassCount"], 1)

    def test_deployed_netty_threads_distinguishes_before_and_after(self) -> None:
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            before = root / "before.txt"
            after = root / "after.txt"
            before.write_text(
                '"DeployMC-netty-boss-1" #1 prio=8\n'
                '"DeployMC-netty-worker-1" #2 prio=8\n'
                '"Server thread" #3 prio=5\n',
                encoding="utf-8",
            )
            after.write_text('"Server thread" #3 prio=5\n', encoding="utf-8")

            threads_before = harness.deployed_netty_threads(before)
            threads_after = harness.deployed_netty_threads(after)

            self.assertEqual(
                threads_before,
                ["DeployMC-netty-boss-1", "DeployMC-netty-worker-1"],
            )
            self.assertEqual(threads_after, [])
            self.assertFalse(set(threads_before).intersection(threads_after))

    def test_smoke_test_checks_auth_and_schema(self) -> None:
        info = {
            "deployMcVersion": "0.1.0-SNAPSHOT",
            "apiVersion": "v1",
            "platform": {
                "softwareName": "Paper",
                "softwareVersion": "1.21.11",
                "minecraftVersion": "1.21.11",
                "javaVersion": "21",
                "operatingSystem": "Test",
            },
            "capabilities": {"command.dispatch": "AVAILABLE"},
        }
        calls: List[Any] = []

        def fake_urlopen(request: Any, **_kwargs: Any) -> FakeResponse:
            calls.append(request)
            if request.get_header("Authorization") is None:
                return FakeResponse(b'{"code":"auth.required"}', status=401)
            return FakeResponse(
                json.dumps(info).encode("utf-8"),
                headers={"ETag": '"abc"', "X-Request-Id": "request-1"},
            )

        result = harness.smoke_test("http://127.0.0.1:1234", "dmc_test", fake_urlopen)

        self.assertEqual(result["apiVersion"], "v1")
        self.assertEqual(result["capabilityCount"], 1)
        self.assertEqual(calls[0].get_header("Authorization"), None)
        self.assertEqual(calls[1].get_header("Authorization"), "Bearer dmc_test")

    def test_check_server_log_detects_token_leak(self) -> None:
        with tempfile.TemporaryDirectory() as directory:
            log = Path(directory) / "server.log"
            log.write_text(
                "DeployMC 0.1.0-SNAPSHOT\nBind: 127.0.0.1:25565\nAuth mode: token\n"
                "WARNING: No external restart script is configured.\n"
                + harness.ADAPTER_RELEASED_LOG
                + "\nSECRET=dmc_leaked\n",
                encoding="utf-8",
            )

            checks = harness.check_server_log(log, "dmc_leaked", 25565)

            self.assertFalse(checks["noTokenInLog"])
            self.assertTrue(checks["pluginLoaded"])
            self.assertTrue(checks["startupBannerBind"])
            self.assertTrue(checks["adapterTasksReleased"])

    def test_write_config_replaces_only_the_bind_port(self) -> None:
        with tempfile.TemporaryDirectory() as directory:
            target = Path(directory) / "config.yml"
            harness.write_config(harness.DEFAULT_CONFIG_TEMPLATE, target, 30123)
            text = target.read_text(encoding="utf-8")

            self.assertIn("port: 30123", text)
            self.assertNotIn("port: 8080", text)
            self.assertIn("auth:", text)
            self.assertIn("  {}:".format(harness.SMOKE_ROLE), text)
            self.assertIn("      - server.read", text)
            self.assertIn("  {}:".format(harness.SMOKE_OWNER), text)
            self.assertIn("      - {}".format(harness.SMOKE_ROLE), text)
            self.assertIn("default-role: none", text)

    def test_prepare_sandbox_uses_distinct_api_and_minecraft_ports(self) -> None:
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            server_jar = root / "server.jar"
            plugin_jar = root / "plugin.jar"
            conflict_jar = root / "conflict.jar"
            server_jar.write_bytes(b"server")
            plugin_jar.write_bytes(b"plugin")
            conflict_jar.write_bytes(b"conflict")

            sandbox = harness.prepare_sandbox(
                root / "work",
                server_jar,
                plugin_jar,
                conflict_jar,
                harness.DEFAULT_CONFIG_TEMPLATE,
                40123,
                40223,
            )

            config = (sandbox["root"] / "plugins" / "DeployMC" / "config.yml").read_text(
                encoding="utf-8"
            )
            properties = (sandbox["root"] / "server.properties").read_text(encoding="utf-8")
            self.assertIn("port: 40123", config)
            self.assertIn("server-port=40223", properties)
            self.assertNotIn("server-port=40123", properties)
            conflict_copy = (
                sandbox["root"] / "plugins" / (harness.CONFLICT_PLUGIN_NAME + ".jar")
            )
            self.assertEqual(conflict_copy.read_bytes(), b"conflict")
            with self.assertRaises(harness.HarnessError):
                harness.prepare_sandbox(
                    root / "work",
                    server_jar,
                    plugin_jar,
                    conflict_jar,
                    harness.DEFAULT_CONFIG_TEMPLATE,
                    40123,
                    40123,
                )

    def test_provision_e2e_token_uses_a_separate_identity(self) -> None:
        with tempfile.TemporaryDirectory() as directory:
            token_dir = Path(directory) / "tokens.d"
            secret = harness.provision_e2e_token(token_dir, lambda _: b"b" * 32)
            record = json.loads((token_dir / "compat-e2e.json").read_text(encoding="utf-8"))

            self.assertEqual(record["id"], harness.E2E_TOKEN_ID)
            self.assertEqual(record["owner"], harness.E2E_OWNER)
            self.assertNotIn(secret, (token_dir / "compat-e2e.json").read_text(encoding="utf-8"))

    def test_write_e2e_config_grants_only_the_declared_permissions(self) -> None:
        with tempfile.TemporaryDirectory() as directory:
            target = Path(directory) / "config.yml"
            harness.write_e2e_config(harness.DEFAULT_CONFIG_TEMPLATE, target, 40123)
            text = target.read_text(encoding="utf-8")

            self.assertIn("port: 40123", text)
            self.assertIn("  {}:".format(harness.E2E_ROLE), text)
            for permission in harness.E2E_PERMISSIONS:
                self.assertIn("      - {}".format(permission), text)
            self.assertIn("  {}:".format(harness.E2E_OWNER), text)
            self.assertNotIn("      - server.restart", text)
            self.assertNotIn("      - tokens.manage.all", text)

    def test_e2e_final_status_waits_for_clean_shutdown(self) -> None:
        checks = {name: True for name in harness.E2E_REQUIRED_CHECKS}
        checks["assetGenerationPassed"] = True

        self.assertTrue(harness.e2e_checks_passed(checks, True, False))
        self.assertTrue(harness.e2e_checks_passed(checks, True, True))

        checks["cleanShutdown"] = False
        self.assertTrue(harness.e2e_checks_passed(checks, True, False))
        self.assertFalse(harness.e2e_checks_passed(checks, True, True))

        checks["cleanShutdown"] = True
        checks["assetGenerationPassed"] = False
        self.assertFalse(harness.e2e_checks_passed(checks, True, True))
        self.assertTrue(harness.e2e_checks_passed(checks, False, True))

    def test_e2e_context_never_stores_the_token(self) -> None:
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            sandbox = {
                "apiPort": 40123,
                "token": "dmc_context_test_token",
                "root": root,
                "serverLog": root / "server.log",
            }
            context_path = root / "context.json"
            harness.write_e2e_context(context_path, sandbox)
            context = json.loads(context_path.read_text(encoding="utf-8"))
            args = argparse.Namespace(entry="paper-26.3")
            result = harness.build_e2e_result(
                args,
                {"project": "paper", "minecraftVersion": "26.3"},
                {"id": 256, "channel": "STABLE", "sha256": "a" * 64, "url": "https://example.invalid"},
                False,
                40123,
                40223,
                {"vendor": "test", "version": "test"},
                sandbox,
            )

            self.assertEqual(context["schema"], harness.E2E_CONTEXT_SCHEMA)
            self.assertEqual(context["baseURL"], "http://127.0.0.1:40123")
            self.assertNotIn("token", context)
            self.assertNotIn(sandbox["token"], context_path.read_text(encoding="utf-8"))
            self.assertNotIn(sandbox["token"], json.dumps(result))
            self.assertFalse(result["checks"]["sampleSeededInSandbox"])

    def test_prepare_e2e_sandbox_seeds_a_sample_without_a_conflict_plugin(self) -> None:
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            server_jar = root / "server.jar"
            plugin_jar = root / "plugin.jar"
            server_jar.write_bytes(b"server")
            plugin_jar.write_bytes(b"plugin")

            sandbox = harness.prepare_e2e_sandbox(
                root / "work",
                server_jar,
                plugin_jar,
                harness.DEFAULT_CONFIG_TEMPLATE,
                40123,
                40223,
            )
            data = sandbox["root"] / "plugins" / "DeployMC"

            self.assertEqual(
                (sandbox["root"] / "plugins" / harness.E2E_SAMPLE_NAME).read_text(
                    encoding="utf-8"
                ),
                harness.E2E_SAMPLE_BODY,
            )
            self.assertFalse((data / harness.E2E_SAMPLE_NAME).exists())
            self.assertEqual(
                (sandbox["root"] / "plugins" / "DeployMC.jar").read_bytes(), b"plugin"
            )
            self.assertFalse((data / "DeployMC.jar").exists())
            result = harness.build_e2e_result(
                argparse.Namespace(entry="paper-26.3"),
                {"project": "paper", "minecraftVersion": "26.3"},
                {"id": 256, "channel": "STABLE", "sha256": "a" * 64, "url": "https://example.invalid"},
                False,
                40123,
                40223,
                {"vendor": "test", "version": "test"},
                sandbox,
            )
            self.assertTrue(result["checks"]["sampleSeededInSandbox"])
            self.assertIn("server-port=40223", (sandbox["root"] / "server.properties").read_text(encoding="utf-8"))
            self.assertFalse(
                any(
                    harness.CONFLICT_PLUGIN_NAME in path.name
                    for path in (sandbox["root"] / "plugins").iterdir()
                )
            )
            with self.assertRaises(harness.HarnessError):
                harness.prepare_e2e_sandbox(
                    root / "work",
                    server_jar,
                    plugin_jar,
                    harness.DEFAULT_CONFIG_TEMPLATE,
                    40123,
                    40123,
                )

    def test_e2e_parser_exposes_the_private_context_flag(self) -> None:
        parser = harness.build_parser()

        args = parser.parse_args(
            ["e2e", "--plugin-jar", "plugin.jar", "--skip-assets", "--context", "private.json"]
        )

        self.assertEqual(args.command, "e2e")
        self.assertEqual(args.context, Path("private.json"))
        self.assertTrue(args.skip_assets)

    def test_render_section_replaces_markers(self) -> None:
        matrix = harness.BEGIN_MARKER + "\nold\n" + harness.END_MARKER + "\n"
        results = [
            {
                "suite": "compat-v1",
                "entry": "paper-26.3",
                "status": "pass",
                "server": {"minecraftVersion": "26.3", "build": 256},
                "runtime": {
                    "os": "Windows",
                    "deployMcCommit": "abc1234",
                    "runUrl": "https://example.invalid/run",
                },
                "finishedAt": "2026-11-20T00:00:00Z",
            }
        ]
        section = harness.render_smoke_section(results)

        self.assertIn("| compat-v1 | paper-26.3 | 26.3 | 256 |", section)
        self.assertIn(harness.BEGIN_MARKER, section)
        self.assertIn(harness.END_MARKER, section)


class StagingHarnessTest(unittest.TestCase):
    def test_prepare_staging_sandbox_loads_one_fixture_jar(self) -> None:
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            server_jar = root / "server.jar"
            fixture_jar = root / "deploymc-test-a-1.0.0.jar"
            server_jar.write_bytes(b"server")
            fixture_jar.write_bytes(b"fixture-1.0.0")

            sandbox = harness.prepare_staging_sandbox(
                root / "work", server_jar, fixture_jar, 40123
            )

            self.assertEqual((sandbox["root"] / "server.jar").read_bytes(), b"server")
            self.assertEqual(sandbox["target"].read_bytes(), b"fixture-1.0.0")
            self.assertTrue(sandbox["updateDir"].is_dir())
            self.assertFalse(sandbox["stagingRoot"].exists())
            self.assertIn("server-port=40123", (sandbox["root"] / "server.properties").read_text(encoding="utf-8"))
            self.assertIn("eula=true", (sandbox["root"] / "eula.txt").read_text(encoding="utf-8"))
            with self.assertRaises(harness.HarnessError):
                harness.prepare_staging_sandbox(
                    root / "work", server_jar, root / "missing.jar", 40124
                )

    def test_staging_probe_arguments_and_command_are_closed(self) -> None:
        digest = "a" * 64
        arguments = harness.staging_probe_arguments(
            Path("server"), Path("staging"), Path("upload.jar"), digest, Path("result.json")
        )

        self.assertEqual(arguments[0], "--sandbox-root")
        self.assertIn("--data-folder", arguments)
        self.assertIn(harness.STAGING_DATA_FOLDER, arguments)
        self.assertEqual(arguments[arguments.index("--declared-sha256") + 1], digest)
        values = {arguments[index]: arguments[index + 1] for index in range(0, len(arguments), 2)}
        for flag in ("--sandbox-root", "--staging-root", "--upload", "--result"):
            self.assertTrue(Path(values[flag]).is_absolute(), flag)
        self.assertEqual(Path(values["--upload"]), Path("upload.jar").resolve())
        with self.assertRaises(harness.HarnessError):
            harness.staging_probe_arguments(
                Path("server"), Path("staging"), Path("upload.jar"), "BAD", Path("result.json")
            )

        with tempfile.TemporaryDirectory() as directory:
            home = Path(directory)
            (home / "lib").mkdir()
            command = harness.staging_probe_command("java", home, arguments)

            self.assertEqual(command[:4], ["java", "-cp", "lib/*", harness.STAGING_PROBE_MAIN])
            self.assertEqual(command[4:], arguments)
        with self.assertRaises(harness.HarnessError):
            harness.staging_probe_command("java", Path(directory), arguments)

    def test_find_part_files_only_reports_staging_parts(self) -> None:
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            (root / "deployments" / "wp53-runtime").mkdir(parents=True)
            (root / "deployments" / "wp53-runtime" / "leftover.part").write_bytes(b"x")
            (root / "deployments" / "wp53-runtime" / "artifact.jar").write_bytes(b"y")

            self.assertEqual(
                harness.find_part_files(root),
                ["deployments/wp53-runtime/leftover.part"],
            )
            self.assertEqual(harness.find_part_files(root / "absent"), [])

    def test_load_staging_probe_result_validates_schema(self) -> None:
        with tempfile.TemporaryDirectory() as directory:
            path = Path(directory) / "probe.json"
            path.write_text(json.dumps({"schema": harness.STAGING_SCHEMA, "passed": True}), encoding="utf-8")
            self.assertTrue(harness.load_staging_probe_result(path)["passed"])

            path.write_text(json.dumps({"schema": "other", "passed": True}), encoding="utf-8")
            with self.assertRaises(harness.HarnessError):
                harness.load_staging_probe_result(path)
            path.unlink()
            with self.assertRaises(harness.HarnessError):
                harness.load_staging_probe_result(path)

    def test_version_observed_pattern_matches_only_the_fixture_signal(self) -> None:
        pattern = re.compile(harness.version_observed_pattern("1.1.0"))

        self.assertIsNotNone(
            pattern.search("[DeployMCTestA] deploymc-test-a enabled; version=1.1.0; config=x")
        )
        self.assertIsNone(pattern.search("deploymc-test-a enabled; version=1.0.0"))

    def test_staging_parser_requires_a_probe_distribution(self) -> None:
        parser = harness.build_parser()

        args = parser.parse_args(
            [
                "staging",
                "--probe-home",
                "probe",
                "--fixture-jar",
                "one.jar",
                "--replacement-jar",
                "two.jar",
            ]
        )

        self.assertEqual(args.command, "staging")
        self.assertEqual(args.probe_home, Path("probe"))
        self.assertEqual(args.fixture_jar, Path("one.jar"))
        self.assertEqual(args.result.name, "staging-v1.json")
        with self.assertRaises(SystemExit):
            parser.parse_args(["staging"])


if __name__ == "__main__":
    unittest.main()
