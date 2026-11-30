# JAR validation contract

> Status: implemented in the Java 8 `core.jar` boundary (2026-11-30). PR #266 merged this
> normative contract at `a5472ef`; PR #267 merged the implementation at `1f8a564`. Final
> consolidated evidence is recorded in `docs/development/implementation-status.md` and
> `docs/development/project-status.md`. This document remains normative for later consumers.
>
> Source: `docs/development/DeployMC_Complete_Master_Development_Specification.md`, WP-5.1
> and Part 7.2. Target release: `v0.6.0` (a target, not a release claim).

DeployMC accepts plugin archives from authenticated users. Reading an archive is a security
boundary: a hostile archive must produce deterministic findings without being extracted,
executed, or allowed to influence a host path. This contract defines a bounded reader, a
closed descriptor profile set, a deterministic validation report, host-supplied policy inputs,
and the stable finding codes that later deployment UI and REST surfaces must use.

## 1. Scope and non-goals

- The validator consumes an in-memory byte array and an immutable host-supplied context. It does
  not open files, resolve paths, start processes, load classes, contact a network, or read server
  internals.
- The validator reads ZIP central-directory metadata only. It MUST NOT extract entries to disk or
  materialize entry bodies except for the bounded descriptor bytes explicitly allowed by section 4.
- Static validation reduces mistakes and obvious malformed input. It MUST NOT be described as
  malware detection, a security guarantee, or proof that a JAR is safe. Every report MUST expose
  `staticOnly: true` so a UI cannot silently omit that limitation.
- The validator does not stage, apply, restart, or roll back a deployment. Those are WP-5.2-WP-5.7
  responsibilities.
- Signature verification is policy-driven. No built-in signing key, certificate store, or remote
  key service is part of WP-5.1. A host-supplied verifier may be injected; when a signature is
  required and no verifier is available, validation fails closed.
- No request parameter may disable a check, raise a limit, or change a policy. Only the
  host-controlled configuration and host-supplied context may do so.

## 2. Inputs and host context

### 2.1 Artifact bytes

- The caller supplies the complete candidate JAR as a byte array. The transport body limit applies
  before this boundary; the validator independently enforces `maxBytes`.
- A byte array that does not begin with a ZIP local-file or empty-archive signature, or whose
  end-of-central-directory record cannot be found in the final 65,557 bytes, produces
  `jar.invalid-input`. No partial report is produced.
- ZIP64 locator or marker produces `jar.zip64-unsupported`. The validator does not partially
  support ZIP64 and must not guess at truncated structures.

### 2.2 Host-supplied context

`JarValidationContext` is immutable and contains only values the host obtained from trusted local
state:

| Field | Type | Meaning |
|---|---|---|
| `platform` | closed enum | `PAPER`, `FOLIA`, `SPIGOT`, `CRAFTBUKKIT`, `BUNGEE`, `WATERFALL`, `VELOCITY`, or `UNKNOWN` |
| `serverApiVersion` | string or null | Host-reported minimum API version in `major.minor` form, or an integer major for Paper-style descriptors |
| `installed` | descriptor summary or null | Name, version, and SHA-256 of the plugin currently installed for this target |
| `installedPlugins` | set or null | Names of plugins the host knows are installed. `null` means the check cannot be performed |
| `allowlistedDigests` | set | Normalized lowercase SHA-256 digests; empty means no allowlist restriction |
| `denylistedDigests` | set | Normalized lowercase SHA-256 digests; empty means no denylist entries |
| `requireDescriptor` | boolean | Mirrors `deploy.jar-policy.require-descriptor` |
| `requireSignature` | boolean | Mirrors `deploy.jar-policy.require-signature` |
| `signatureVerifierId` | string or null | Id of a host-registered verifier; `null` when none is registered |
| `signatureVerifier` | callback or null | Host-supplied verifier implementation selected by `signatureVerifierId` |
| `limits` | limits object | Host-owned bounds from section 3 |

The host MUST resolve policy files through `SandboxResolver` and supply only parsed values. The
validator never receives a policy path. A context containing an unknown enum value, an unparsable
version, or a digest that is not 64 hexadecimal characters is a programming or host-policy error;
it is never converted into a finding about the artifact.

## 3. Bounds

Host configuration owns every bound. A caller may supply values at or below the configured
maximum, never above it. Bounds are inclusive: a value exactly at the bound is accepted and the
first unit beyond it fails. Exceeding a bound produces an ERROR finding with the matching code
from section 8 and maps to `validation.limit-exceeded` as defined in section 9.

| Bound | Default | Applies to | Exceeded code |
|---|---:|---|---|
| `maxBytes` | 67,108,864 (64 MiB) | Candidate byte array | `jar.byte-limit` |
| `maxEntries` | 100,000 | Central-directory entries | `jar.entry-limit` |
| `maxUncompressedBytes` | 536,870,912 (512 MiB) | Sum of declared uncompressed sizes | `jar.uncompressed-limit` |
| `maxCompressionRatio` | 200 | Per-entry `uncompressed / max(compressed, 1)` | `jar.compression-ratio` |
| `maxEntryNameBytes` | 1,024 | UTF-8 bytes in one entry name | `jar.name-limit` |
| `maxDescriptorBytes` | 262,144 | One descriptor entry body | `jar.descriptor-limit` |
| `maxDescriptorTotalBytes` | 1,048,576 | All descriptor bodies combined | `jar.descriptor-limit` |
| `maxDependencies` | 64 | Required plus soft dependencies per descriptor | `jar.dependency-limit` |
| `maxFindings` | 200 | Findings in one report | `jar.findings-truncated` |

Findings are sorted before truncation. The verdict is computed from the complete ordered set,
not from the truncated list. When more than `maxFindings` findings exist, the report keeps the
first `maxFindings - 1` and appends one INFO finding with code `jar.findings-truncated`. A finding
omitted by truncation MUST NOT change the verdict.

## 4. Safe archive reading

The reader MUST iterate the central directory in a deterministic order (sorted by decoded entry
name) and MUST NOT follow data descriptors into unbounded reads.

For every entry:

- Decode the name as strict UTF-8. Invalid UTF-8, NUL, or control characters produce
  `jar.descriptor-invalid` when the entry is a descriptor and `jar.invalid-input` otherwise.
- Normalize backslashes to `/` for safety checks only. Reject an absolute name, a Windows drive
  prefix, an empty segment, or any `..` segment with `jar.zip-slip`. The original name is retained
  for the finding pointer; the normalized form is never written to a file.
- Reject symlink external-attribute modes with `jar.symlink-entry`. The validator does not create
  links, but the finding prevents a later consumer from treating the entry as a regular file.
- Reject encryption flags with `jar.encrypted-entry`.
- Accept only stored (0) and deflate (8) compression methods. Any other method produces
  `jar.unsupported-compression`.
- Verify the CRC of each descriptor body before parsing. A mismatch produces `jar.crc-mismatch`.
  Non-descriptor bodies are not read or CRC-checked, so their declared values are used only for the
  size and ratio bounds.
- Compare each entry name against every earlier name. An exact or normalized duplicate produces
  `jar.duplicate-entry`. A duplicate descriptor name additionally produces
  `jar.descriptor-duplicate`.

Descriptor bodies are read only when their entry name is in the closed set below and their declared
uncompressed size is within `maxDescriptorBytes` and `maxDescriptorTotalBytes`. A leading UTF-8
BOM is skipped for parsing and recorded as INFO `jar.descriptor-bom`; it still counts against the
byte bounds. Descriptor aliases, custom YAML tags, and multiple YAML documents are rejected with
`jar.descriptor-invalid`.

## 5. Descriptor profiles

The descriptor name set is closed and case-sensitive:

| Name | Family | Compatible host platforms | Format |
|---|---|---|---|
| `plugin.yml` | BUKKIT | `PAPER`, `FOLIA`, `SPIGOT`, `CRAFTBUKKIT` | YAML |
| `paper-plugin.yml` | PAPER | `PAPER`, `FOLIA` | YAML |
| `bungee.yml` | BUNGEE | `BUNGEE`, `WATERFALL` | YAML |
| `velocity-plugin.json` | VELOCITY | `VELOCITY` | strict JSON |

Required scalar fields:

| Family | `name` | `version` | `main` | `api-version` | Dependencies |
|---|---|---|---|---|---|
| BUKKIT | required | required | required | optional | `depend`, `softdepend`, `loadbefore` |
| PAPER | required | required | required | optional | `depend`, `softdepend`, `loadbefore` |
| BUNGEE | required | required | required | optional | `depends`, `softdepends` |
| VELOCITY | `id` required | required | required | not used | `dependencies[].id` with `optional` |

Field rules:

- Names and dependency ids match `[A-Za-z0-9_.-]{1,64}` after trimming; anything else produces
  `jar.descriptor-invalid`.
- Versions are at most 64 characters and contain no control characters. An optional leading `v`
  is ignored for comparison.
- `main` is a Java binary name whose segments match `[A-Za-z_$][A-Za-z0-9_$]*`. This is a syntax
  check only; no class is loaded.
- `load`, when present, is one of `STARTUP`, `POSTWORLD`, or `ENABLE`.
- Dependency lists are sorted and deduplicated in the report. More than `maxDependencies` entries
  produce `jar.dependency-limit`.
- Missing required fields or a non-scalar value where a scalar is required produce
  `jar.descriptor-invalid`.

When more than one descriptor is present, every descriptor is parsed and checked. All declared
names MUST match case-insensitively; a mismatch produces `jar.descriptor-name-mismatch`. The
primary descriptor is the matching family for the host platform, preferring `paper-plugin.yml` over
`plugin.yml` on `PAPER` and `FOLIA`. If no descriptor matches the host platform, the validator
produces `jar.platform-mismatch`. Non-matching descriptors produce INFO
`jar.other-platform-descriptor` and never by themselves reject the artifact. A missing descriptor
produces `jar.descriptor-missing` with ERROR severity when `requireDescriptor` is true and INFO
severity when it is false.

## 6. Comparison checks

### 6.1 Platform

A known host platform is required for an authoritative platform decision. `UNKNOWN` produces
WARNING `jar.platform-unknown`, and the report's `checks.platform` value is `false`; the validator
MUST NOT claim platform compatibility in that case.

### 6.2 API version

The host and descriptor versions are normalized to numeric major and optional minor components.
A recognized format permits these outcomes:

- Descriptor major greater than the server major: ERROR `jar.api-version-newer`.
- Same major and descriptor minor greater than the server minor: WARNING
  `jar.api-version-minor-newer`.
- Otherwise: no finding.

An absent value produces INFO `jar.api-version-missing`. An unrecognized format produces INFO
`jar.api-version-unknown`; it is never silently treated as compatible. In either case
`checks.apiVersion` is `false`. When `checks.platform` is `false`, API-version findings remain
informational and cannot change the verdict.

### 6.3 Installed version

Version comparison uses the primary descriptor name and version and the host-supplied installed
summary:

- No installed summary: INFO `jar.installed-unknown`.
- Installed name differs: WARNING `jar.name-differs-from-installed`; version comparison is skipped.
- Candidate version lower: WARNING `jar.version-older`.
- Candidate version equal: INFO `jar.version-same`.
- Candidate version higher: INFO `jar.version-newer`.
- Either version is unrecognized: INFO `jar.version-unknown`, with `checks.version` set to `false`.

A downgrade is reported, not automatically rejected. Policy that refuses downgrades belongs to a
later deployment-approval work package.

### 6.4 Dependencies

When `installedPlugins` is `null`, the validator emits WARNING `jar.dependencies-unchecked` and
sets `checks.dependencies` to `false`. Otherwise a missing required dependency is ERROR
`jar.dependency-missing` and a missing soft dependency is WARNING `jar.soft-dependency-missing`.
`loadbefore` entries are informational only.

## 7. Hash and signature policy

### 7.1 Hash lists

The host resolves `deploy.jar-policy.hash-allowlist-file` and `hash-denylist-file` through
`SandboxResolver` relative to the data directory, never from request input. Each file MUST be
strict UTF-8, at most 64 KiB and at most 1,024 lines. Blank lines and lines beginning with `#`
are ignored. Every remaining line MUST be exactly 64 hexadecimal characters; values are
normalized to lowercase and duplicates collapse. A malformed or unreadable policy file fails
closed with ERROR `jar.hash-policy-invalid`.

The validator computes SHA-256 over the complete candidate bytes. The denylist wins over the
allowlist:

- Denylist match: ERROR `jar.hash-denied`.
- Non-empty allowlist with no match: ERROR `jar.hash-not-allowed`.
- Otherwise: INFO `jar.hash-checked`.

The report contains the candidate digest but never a policy file path or its raw lines.

### 7.2 Signature

Configuration adds two host-controlled keys under `deploy.jar-policy`: `require-signature`
(boolean, default `false`) and `signature-verifier-id` (string, default `""`). Both are
hot-reloadable only when the host can revalidate them; a missing or unknown verifier id fails
closed when `require-signature` is true.

- `require-signature=false`: INFO `jar.signature-not-required`; the verifier is not invoked.
- `require-signature=true` and no verifier is registered: ERROR `jar.signature-unavailable`.
- Verifier reports invalid, throws, or exceeds its host-defined budget: ERROR
  `jar.signature-invalid`.
- Verifier reports valid: INFO `jar.signature-verified`.

No report field contains signature bytes, key material, certificates, or a raw verifier exception.
A successful signature result means only that the injected verifier accepted the bytes under its
own policy; it does not imply compatibility or safety.

## 8. Report and stable finding codes

`JarValidationReport` is immutable and contains:

| Field | Type | Meaning |
|---|---|---|
| `sha256` | string | `sha256:<lowercase-hex>` of the complete candidate bytes |
| `size` | long | Candidate byte count |
| `verdict` | `ALLOW` or `REJECT` | `REJECT` iff at least one ERROR finding exists |
| `staticOnly` | boolean | Always `true` |
| `checks` | object | `zip`, `descriptor`, `platform`, `apiVersion`, `version`, `dependencies`, `hash`, `signature` booleans |
| `descriptor` | object or null | Normalized name, version, main, apiVersion, load, family, dependencies, softDependencies |
| `findings` | list | Deterministically ordered `JarFinding` values |

`JarFinding` contains `severity` (`ERROR`, `WARNING`, or `INFO`), a stable `code` from the table
below, an optional `pointer` (entry name, descriptor key, or empty for the whole artifact), and
at most eight safe `parameters`. Parameters never contain file content, tokens, host paths, raw
exceptions, or secrets. Findings are ordered by severity (`ERROR`, `WARNING`, `INFO`), then code,
then pointer, then parameters.

```json
{
  "sha256": "sha256:c86baf83b1fb0eb0d572f39484c242210896c6adf9cc9342d5c16c4de70c9bdc",
  "size": 20480,
  "verdict": "REJECT",
  "staticOnly": true,
  "checks": {
    "zip": true,
    "descriptor": true,
    "platform": true,
    "apiVersion": true,
    "version": true,
    "dependencies": false,
    "hash": false,
    "signature": false
  },
  "descriptor": {
    "family": "PAPER",
    "name": "ExamplePlugin",
    "version": "1.2.3",
    "main": "com.example.ExamplePlugin",
    "apiVersion": "1.21",
    "load": "POSTWORLD",
    "dependencies": ["Vault"],
    "softDependencies": ["PlaceholderAPI"]
  },
  "findings": [
    {
      "severity": "ERROR",
      "code": "jar.dependency-missing",
      "pointer": "/depend/Vault",
      "parameters": ["Vault"]
    }
  ]
}
```

Stable finding codes:

| Code | Severity | Meaning |
|---|---|---|
| `jar.invalid-input` | ERROR | Not a supported ZIP archive or the central directory is unusable |
| `jar.zip64-unsupported` | ERROR | ZIP64 marker or locator was found |
| `jar.zip-slip` | ERROR | Entry name escapes the intended root |
| `jar.duplicate-entry` | ERROR | Entry name occurs more than once |
| `jar.symlink-entry` | ERROR | Entry carries a symlink mode |
| `jar.encrypted-entry` | ERROR | Entry carries an encryption flag |
| `jar.unsupported-compression` | ERROR | Compression method is neither stored nor deflate |
| `jar.crc-mismatch` | ERROR | Descriptor body CRC does not match the central directory |
| `jar.descriptor-invalid` | ERROR | Descriptor syntax or required field is invalid |
| `jar.descriptor-duplicate` | ERROR | The same descriptor name occurs more than once |
| `jar.descriptor-name-mismatch` | ERROR | Multiple descriptors declare different names |
| `jar.descriptor-missing` | ERROR or INFO | No descriptor; ERROR only when `requireDescriptor` is true |
| `jar.platform-mismatch` | ERROR | No parsed descriptor matches the host platform |
| `jar.api-version-newer` | ERROR | Descriptor API major is newer than the server |
| `jar.dependency-missing` | ERROR | A required dependency is not known to the host |
| `jar.hash-policy-invalid` | ERROR | A host hash-policy file is unreadable or malformed |
| `jar.hash-denied` | ERROR | Candidate digest is on the denylist |
| `jar.hash-not-allowed` | ERROR | Allowlist is non-empty and does not contain the candidate digest |
| `jar.signature-unavailable` | ERROR | Signature required but no verifier is registered |
| `jar.signature-invalid` | ERROR | Injected verifier rejected the candidate |
| `jar.byte-limit` | ERROR | `maxBytes` exceeded |
| `jar.entry-limit` | ERROR | `maxEntries` exceeded |
| `jar.uncompressed-limit` | ERROR | `maxUncompressedBytes` exceeded |
| `jar.compression-ratio` | ERROR | `maxCompressionRatio` exceeded |
| `jar.name-limit` | ERROR | `maxEntryNameBytes` exceeded |
| `jar.descriptor-limit` | ERROR | A descriptor byte bound exceeded |
| `jar.dependency-limit` | ERROR | `maxDependencies` exceeded |
| `jar.platform-unknown` | WARNING | Host platform is `UNKNOWN` |
| `jar.api-version-minor-newer` | WARNING | Descriptor minor is newer within the same major |
| `jar.version-older` | WARNING | Candidate version is older than the installed version |
| `jar.name-differs-from-installed` | WARNING | Declared name differs from the installed plugin name |
| `jar.dependencies-unchecked` | WARNING | Host did not supply an installed-plugin set |
| `jar.soft-dependency-missing` | WARNING | A soft dependency is not known to the host |
| `jar.other-platform-descriptor` | INFO | A parsed descriptor targets a different platform |
| `jar.api-version-missing` | INFO | Descriptor has no API version |
| `jar.api-version-unknown` | INFO | API version is not in a recognized numeric form |
| `jar.installed-unknown` | INFO | Host did not supply an installed summary |
| `jar.version-newer` | INFO | Candidate version is newer than the installed version |
| `jar.version-same` | INFO | Candidate version equals the installed version |
| `jar.version-unknown` | INFO | A version is not in a recognized comparable form |
| `jar.descriptor-bom` | INFO | A descriptor began with a UTF-8 BOM |
| `jar.hash-checked` | INFO | Hash policy was evaluated without a denial |
| `jar.signature-not-required` | INFO | Signature policy is disabled |
| `jar.signature-verified` | INFO | Injected verifier accepted the candidate |
| `jar.findings-truncated` | INFO | `maxFindings` was reached and further findings were omitted |

## 9. REST mapping and localization

`jar.*` codes are finding codes in `errors[]`; they are never top-level Problem `code` values.
When this report is exposed through a later deployment API, the mapping MUST be:

| Finding group | Top-level Problem |
|---|---|
| Archive or descriptor structure | `deployments.artifact-invalid` (422) |
| Platform, API, dependency, hash, or signature policy | `deployments.validation-failed` (422) |
| Any bound in section 3 | `validation.limit-exceeded` (413), with the finding code in `errors[]` |

Stable codes are never translated. Java findings use `code.<finding-code>` keys in the
`core.validation` English and Japanese message catalogs. Web keys for a later UI are reserved
under `deployments.validation.jar.*` and MUST come from both Web catalogs when that UI is added.
Localized details MUST NOT interpolate file content, policy paths, or raw exceptions.

## 10. Evidence required before implementation is claimed

The implementation PR MUST record exact commands and results for:

- Java 8 core tests covering every section 8 code, deterministic ordering, truncation, and a byte
  array at each bound and one unit beyond it.
- The PART 35 hostile-input corpus fed through the real validator: `zip-slip`, `zip-bomb`,
  `duplicate-entries`, `duplicate-descriptor`, `encrypted-entry`, and `symlink-entry`. A static
  source review is not sufficient; the manifest's `current.reader` values must not be rewritten as
  product evidence without an executed test.
- Descriptor profiles for all four closed families, including a present-but-mismatched family and
  an unknown host platform.
- Hash allowlist, denylist, denylist-wins, malformed policy, required-signature-without-verifier,
  and verifier-rejection cases.
- `node tools/build/verify-all.cjs`, `.\gradlew.bat spotlessCheck --console=plain
  --no-configuration-cache`, and `git diff --check` from the repository root.

The section 10 evidence was recorded by PRs #266 and #267 and is consolidated in the development
status pages. The Java 8 validator, its localized findings, and the PART 35 hostile-archive tests
are implemented, but no deployment engine, REST route, Web UI, running-server result, malware
detection, support tier, release, or `v0.6.0` tag is claimed by this specification.
