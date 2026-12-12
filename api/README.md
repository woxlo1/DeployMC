# DeployMC Java API

The public, in-process Java API for third-party plugins. The artifact is JDK-only, compiles with
`--release 8`, and is versioned independently of the product and of the HTTP API. The normative
contract is [`specification/api/java-api.md`](../specification/api/java-api.md).

## Layout

- `src/main/java/io/github/woxlo1/deploymc/api/` - exported v1 types.
- `src/main/java/io/github/woxlo1/deploymc/api/event/` - event registry and payload interfaces.
- `src/main/java/io/github/woxlo1/deploymc/api/schema/` - configuration schema model.
- `src/main/java/io/github/woxlo1/deploymc/api/internal/` - implementation helpers. This package is
  excluded from Javadoc and from the compatibility gate.
- `baseline/api-signatures.txt` - reviewed public-surface baseline used by the compatibility gate.

A compiling sample consumer lives in [`examples/java-api-plugin/`](../examples/java-api-plugin/README.md).

## Verification

From the repository root:

```powershell
.\gradlew.bat :api:test :api:javadoc :api:apiSignatureCheck spotlessCheck --console=plain --no-configuration-cache
```

- `:api:javadoc` runs with `-Xdoclint:all` and `-Werror`; a missing or malformed comment fails the
  build. `:api:check` depends on it.
- `:api:apiSignatureCheck` compares the compiled public surface against the baseline and fails when
  a public type, member, modifier, descriptor, superclass, or implemented interface was removed or
  changed. Additions are reported but allowed, as a minor release may add them.

## Refreshing the compatibility baseline

The API artifact has not been released, so no previous JAR exists for japicmp to resolve. The gate
therefore uses a committed signature file generated with `javap -public -s`. Refresh it only for an
intentional, reviewed API change:

1. Change the API and add the matching `specification/api/CHANGELOG.md` entry (major version for a
   removal or incompatible signature change).
2. Run `.\gradlew.bat :api:dumpApiBaseline`.
3. Review the diff of `api/baseline/api-signatures.txt`: every removed line must be explained by
   the changelog entry and approved in review.
4. Commit the source change, the changelog entry, and the refreshed baseline together.

Never regenerate the baseline merely to make a failing build green.
