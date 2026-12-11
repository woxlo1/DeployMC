# OpenAPI baseline

`openapi.yaml` is the last approved API contract used by `tools/spec/check-breaking.cjs`
to detect breaking changes in `specification/api/openapi.yaml`.

Until the first public release exists, the baseline is seeded from the current document. Refreshing
it is an explicit, reviewed act and must be recorded in `specification/api/CHANGELOG.md`:

```powershell
node tools/spec/check-breaking.cjs --write-baseline specification/api/openapi.yaml specification/api/baseline/openapi.yaml
```

Normal check runs never write:

```powershell
node tools/spec/check-breaking.cjs specification/api/baseline/openapi.yaml specification/api/openapi.yaml
```

The checker reports removed paths, operations, parameters, responses, media types, schema
properties, enum values, type changes, new required parameters or properties, removed component
schemas, and removed security requirements as breaking. Additive changes are reported as
informational only.
