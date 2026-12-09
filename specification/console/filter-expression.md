# Log filter expression language

Version 1. This is the shared, safe filter language for the server, CLI, and UI described in
PART 24.8 of the master specification. The Java implementation is
`io.github.woxlo1.deploymc.core.console.LogFilterParser`; the cross-implementation conformance
vectors are `tests/fixtures/filter-vectors/filter-vectors.json`.

## Grammar

```ebnf
expression  = or ;
or          = and , { "OR" , and } ;
and         = not , { "AND" , not } ;
not         = "NOT" , not | primary ;
primary     = "(" , or , ")" | predicate ;
predicate   = time | comparison | field ;
time        = ( "since" | "until" ) , ":" , value ;
comparison  = "level" , ( ">=" | "<=" | ">" | "<" | "==" | "=" ) , level ;
field       = ( "logger" | "plugin" | "thread" | "text" ) , ( ":" | "~" ) , value ;
value       = quoted | regex | bare ;
quoted      = '"' , { escaped | ? any character except '"' ? } , '"' ;
escaped     = "\\" , ( '"' | "\\" ) ;
regex       = "/" , { escaped | ? any character except unescaped "/" ? } , "/" ;
bare        = ? one or more characters other than whitespace, "(" or ")" ? ;
level       = "TRACE" | "DEBUG" | "INFO" | "WARN" | "ERROR" | "FATAL" ;
```

Keywords are case-insensitive. Precedence is `NOT` > `AND` > `OR`. Parentheses group. A quoted
value keeps its characters; only `\"` and `\\` are unescaped, and other backslash pairs are
preserved literally.

## Fields and operators

| Field | Form | Meaning |
|---|---|---|
| `level` | `level>=WARN`, `level<=INFO`, `level>INFO`, `level<ERROR`, `level=WARN`, `level==WARN` | Compares normalized severity: `TRACE < DEBUG < INFO < WARN < ERROR < FATAL`. An unknown event level never matches. |
| `logger` | `logger:Name`, `logger:"Name"`, `logger:/regex/` | Exact match for literal/quoted values; regex uses `find()`. |
| `plugin` | `plugin:"My Plugin"` | Same matching rules as `logger`. |
| `thread` | `thread:/Server thread/` | Same matching rules as `logger`. |
| `text` | `text~"substring"`, `text~/regex/`, `text:value` | `~` means substring for plain and quoted values; `/regex/` means regex `find()`; `:` means exact match. |
| `since` | `since:10m` | Event timestamp is at or after `now - duration`. Units: `ms`, `s`, `m`, `h`, `d`; maximum 365 days. |
| `until` | `until:2026-01-15T09:00Z` | Event timestamp is at or before the instant. ISO-8601 with an offset. |

Unknown fields are rejected, never ignored.

## Limits

| Limit | Value |
|---|---|
| Expression length | 4096 characters |
| Regex body length | 256 characters |
| Parenthesis nesting | 16 |
| Relative duration | 365 days |

## Regex safety

Regex bodies are compiled once at parse time and evaluated against bounded record text. To reduce
catastrophic backtracking, a regex with a backreference or a quantified group whose body is itself
quantified (for example `((a+)+)$`) is rejected before compilation. This is a strict-limit
mitigation, not a proof of linear-time matching; the Java engine is not a linear-time engine.

## Rejection codes

| Code | Meaning |
|---|---|
| `syntax.empty` | Empty or whitespace-only expression. |
| `syntax.unbalanced-parenthesis` | Missing or unexpected parenthesis. |
| `syntax.unterminated-quote` | Quoted value without a closing quote. |
| `syntax.unterminated-regex` | Regex value without a closing slash. |
| `syntax.unexpected-token` | Input that does not fit the grammar. |
| `syntax.missing-value` | Operator without a value. |
| `syntax.nesting-too-deep` | More than 16 nested groups. |
| `field.unknown` | Field name outside the table above. |
| `level.invalid` | Level outside the closed vocabulary. |
| `duration.invalid` | Relative duration without a unit, malformed, or too large. |
| `timestamp.invalid` | Absolute time that is not an ISO-8601 instant with an offset. |
| `operator.unknown` | Operator not declared for that field. |
| `regex.complexity` | Backreference or nested quantifier. |
| `regex.too-long` | Regex body over 256 characters. |
| `regex.invalid` | Regex that does not compile. |
| `expression.too-long` | Expression over 4096 characters. |

## Canonical AST

The conformance vectors use a fixture-notation AST. It is a documented interchange shape, not a
runtime API:

- `{"kind":"comparison","field":"level","operator":">=","value":"WARN"}`
- `{"kind":"field","field":"logger","mode":"literal","value":"MyRpgPlugin"}` with mode
  `literal`, `quoted`, `substring`, or `regex`
- `{"kind":"time","field":"since","value":"10m"}`
- `{"kind":"boolean","operator":"AND","operands":[...]}`
- `{"kind":"not","operand":{...}}`

## Conformance and scope

`LogFilterVectorTest` parses the shared manifest and checks every accepted vector's AST and
`expectedMatch` (against the sample or per-vector event and the fixed `evaluationContext.now`),
and every rejected vector's stable reason code. `LogRingBufferTest` checks bounded buffering,
indexed time/level lookup, gap evidence, and filter evaluation inside a query.

This version is implemented in Java only. The TypeScript and Rust consumers remain
`not-implemented`, and no CLI command, Web UI filter, REST endpoint, or in-game command consumes
the language yet.
