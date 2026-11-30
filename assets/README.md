# CI-generated documentation assets

These files were captured from the real authenticated Web UI during the WP-4.9 Playwright E2E run,
not drawn or copied from another project. They are documentation examples only: they do not establish
a support tier, a release, or a claim that every product screen is complete.

## Provenance

- Contract: [`docs/development/e2e-and-docs-automation-contract.md`](../docs/development/e2e-and-docs-automation-contract.md)
- Generator: [`tests/e2e/scripts/generate-assets.mjs`](../tests/e2e/scripts/generate-assets.mjs)
- CI run: [`46239105583`](https://github.com/woxlo1/DeployMC/actions/runs/46239105583)
- CI merge commit used by the run: `2bad96271ec0eb1bb3620c9eb980df0b0891d17b`
- Implementation merged to `main` at `9e1e8e9e71781fe062d3730d5cfa24a4ffcbabdb`
- Artifact: `wp49-docs-assets`, id `15300653660`, 1,536,722 bytes
- Server: Paper `26.3` build `256`, SHA-256
  `c86baf83b1fb0eb0d572f39484c242210896c6adf9cc9342d5c16c4de70c9bdc`, Java `25.0.5.1`
- Playwright result: `10 passed`, `4 skipped` (`NOT IMPLEMENTED` scenarios)
- Token handling: the bearer token was supplied only to the Playwright child process; the identity
  screenshot is captured after login clears the input, and no token appears in these assets.

## Inspection performed before committing

The artifact was downloaded and all 14 files were inspected with Pillow 13.0.0. All PNG and GIF
images are 1280x800. Each GIF has 6 frames at 250 ms per frame. File sizes and SHA-256 digests were
verified against the downloaded bytes and are listed below.

Visual review and OCR were **not performed** by this contributor: no image renderer or `tesseract`
was available. The evidence here is structural and cryptographic, not a human judgment about the
readability or aesthetic quality of the images.

| File | Bytes | SHA-256 |
|---|---:|---|
| `demo/en-demo.gif` | 227981 | `9473c13515693139fe8fadd963e40177ab21b683a1c9c445918e5da6c1e6d7f7` |
| `demo/ja-demo.gif` | 241637 | `d328aa13983cb0a71348188e83c632c78b792b292aa88971271a45558df2395e` |
| `screenshots/en/about.png` | 73484 | `13f2d66d5b598f9ca3fb8dddee811f611ac653b82ecc1cbd7f67389c3a50a322` |
| `screenshots/en/dashboard.png` | 70257 | `cdaf546d329b5375c45948cace503118149f095f31ab22d01e93163ee85de87d` |
| `screenshots/en/doctor.png` | 98704 | `b2fe5eb8e274e0d48eedd43126c27be970545316b3caa8398698f0d775693583` |
| `screenshots/en/files.png` | 102129 | `b1f0db0082c440dc1e7e27a06bb5e0ef93fcc5acc8a916d0185486ae583d9828` |
| `screenshots/en/identity.png` | 90925 | `f1a7ddb1cde2bd31e1bce7889bbd2ae327cec26af849bb4507b48b1358e4d61c` |
| `screenshots/en/snapshots.png` | 91686 | `5cd8e0c4842f6c132dde977c976509691e1ea387315f75c1431b1b3ae9c230a1` |
| `screenshots/ja/about.png` | 82958 | `7e91776a7294b82c6f1e57e017e40c5d4ddb85e7dbdb05ec9789ac3fcd8d7ab3` |
| `screenshots/ja/dashboard.png` | 80425 | `6e743c7b7e136278e3ce90441f74e1a6429b3d1881cfd58d6d69ef73902ad1f8` |
| `screenshots/ja/doctor.png` | 100228 | `1b8da647f9f607373eafc6ba62aabc7e72509076003d54283413298aacfdf62b` |
| `screenshots/ja/files.png` | 116419 | `b4a0120a93251e69b97c446f185983d8ed1e2a299fc784af25a470b189e5fc94` |
| `screenshots/ja/identity.png` | 102679 | `5e5bf8eab3124108c05eec14c683afabb1f71c2a2b69d604a0384444f678356b` |
| `screenshots/ja/snapshots.png` | 111207 | `38aa6ef48e342739220eaa96eec6a7a35ebdd94628e58c02bda69c3ecbb33d52` |
