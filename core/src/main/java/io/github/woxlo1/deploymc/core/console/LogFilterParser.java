package io.github.woxlo1.deploymc.core.console;

import io.github.woxlo1.deploymc.core.log.LogLevel;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/**
 * Parser for the PART 24.8 log filter expression language. The same class serves the server, CLI,
 * and UI; the canonical AST matches the cross-implementation vectors in {@code
 * tests/fixtures/filter-vectors}.
 *
 * <p>Grammar:
 *
 * <pre>
 * expression  := or
 * or          := and (OR and)*
 * and         := not (AND not)*
 * not         := NOT not | primary
 * primary     := '(' or ')' | predicate
 * predicate   := time | comparison | field
 * time        := ('since'|'until') ':' value
 * comparison  := 'level' ('&gt;='|'&lt;='|'&gt;'|'&lt;'|'=='|'=') level
 * field       := ('logger'|'plugin'|'thread'|'text') (':'|'~') value
 * value       := quoted | regex | bare
 * </pre>
 */
public final class LogFilterParser {

  private static final List<String> STRING_FIELDS =
      Collections.unmodifiableList(Arrays.asList("logger", "plugin", "thread", "text"));
  private static final Set<String> LEVELS =
      Collections.unmodifiableSet(
          new HashSet<String>(Arrays.asList("TRACE", "DEBUG", "INFO", "WARN", "ERROR", "FATAL")));
  private static final Pattern DURATION = Pattern.compile("(\\d{1,9})(ms|s|m|h|d)");

  private final String source;
  private int position;
  private int depth;

  private LogFilterParser(String source) {
    this.source = source;
  }

  /** Parses one expression or throws a stable rejection code. */
  public static LogFilter parse(String expression) throws LogFilterException {
    if (expression == null || expression.trim().isEmpty()) {
      throw new LogFilterException("syntax.empty", "Expression must not be empty.");
    }
    if (expression.length() > LogFilterLimits.MAX_EXPRESSION_LENGTH) {
      throw new LogFilterException("expression.too-long", "Expression exceeds the limit.");
    }
    LogFilterParser parser = new LogFilterParser(expression);
    LogFilter filter = parser.parseOr();
    parser.skipWhitespace();
    if (!parser.atEnd()) {
      throw new LogFilterException(
          "syntax.unexpected-token", "Unexpected input at offset " + parser.position + ".");
    }
    return filter;
  }

  private LogFilter parseOr() throws LogFilterException {
    List<LogFilter> operands = new ArrayList<LogFilter>();
    operands.add(parseAnd());
    while (consumeKeyword("OR")) {
      operands.add(parseAnd());
    }
    return combine("OR", operands);
  }

  private LogFilter parseAnd() throws LogFilterException {
    List<LogFilter> operands = new ArrayList<LogFilter>();
    operands.add(parseNot());
    while (consumeKeyword("AND")) {
      operands.add(parseNot());
    }
    return combine("AND", operands);
  }

  private LogFilter parseNot() throws LogFilterException {
    skipWhitespace();
    if (consumeKeyword("NOT")) {
      return new NotFilter(parseNot());
    }
    return parsePrimary();
  }

  private LogFilter parsePrimary() throws LogFilterException {
    skipWhitespace();
    if (atEnd()) {
      throw new LogFilterException("syntax.unexpected-token", "Expression ended early.");
    }
    if (peek() == '(') {
      position++;
      depth++;
      if (depth > LogFilterLimits.MAX_NESTING_DEPTH) {
        throw new LogFilterException("syntax.nesting-too-deep", "Too many nested groups.");
      }
      LogFilter inner = parseOr();
      skipWhitespace();
      if (atEnd() || peek() != ')') {
        throw new LogFilterException(
            "syntax.unbalanced-parenthesis", "Opening parenthesis has no matching close.");
      }
      position++;
      depth--;
      return inner;
    }
    if (peek() == ')') {
      throw new LogFilterException(
          "syntax.unbalanced-parenthesis", "Unexpected closing parenthesis.");
    }
    return parsePredicate();
  }

  private LogFilter parsePredicate() throws LogFilterException {
    String field = readField();
    if (field.isEmpty()) {
      throw new LogFilterException(
          "syntax.unexpected-token", "Expected a field at offset " + position + ".");
    }
    String name = field.toLowerCase(Locale.ROOT);
    skipWhitespace();

    if ("since".equals(name) || "until".equals(name)) {
      if (atEnd() || peek() != ':') {
        throw new LogFilterException("operator.unknown", field + " uses ':' only.");
      }
      position++;
      Value value = readValue();
      if ("since".equals(name)) {
        long millis = parseDuration(value.text);
        return new TimeFilter(name, value.text, millis, null);
      }
      Instant instant = parseInstant(value.text);
      return new TimeFilter(name, value.text, 0L, instant);
    }

    if (!STRING_FIELDS.contains(name) && !"level".equals(name)) {
      throw new LogFilterException("field.unknown", field + " is not a declared filter field.");
    }

    if (!atEnd() && isComparisonStart(peek())) {
      String operator = readComparison();
      Value value = readValue();
      if (!"level".equals(name)) {
        throw new LogFilterException(
            "operator.unknown", "Only 'level' supports comparison operators.");
      }
      if (!LEVELS.contains(value.text.toUpperCase(Locale.ROOT))) {
        throw new LogFilterException("level.invalid", value.text + " is not a declared log level.");
      }
      return new ComparisonFilter(operator, value.text);
    }

    if (atEnd() || (peek() != ':' && peek() != '~')) {
      throw new LogFilterException(
          "syntax.unexpected-token", "Expected an operator after " + field + ".");
    }
    char separator = peek();
    position++;
    if ("level".equals(name)) {
      throw new LogFilterException("operator.unknown", "level uses comparison operators only.");
    }

    Value value = readValue();
    Pattern pattern = value.regex ? compileRegex(value.text) : null;
    Mode mode;
    if (value.regex) {
      mode = Mode.REGEX;
    } else if (separator == '~') {
      mode = Mode.SUBSTRING;
    } else if (value.quoted) {
      mode = Mode.QUOTED;
    } else {
      mode = Mode.LITERAL;
    }
    return new FieldFilter(name, mode, value.text, pattern);
  }

  private String readField() {
    int start = position;
    while (!atEnd()) {
      char character = peek();
      if (Character.isLetterOrDigit(character)
          || character == '_'
          || character == '-'
          || character == '.') {
        position++;
      } else {
        break;
      }
    }
    return source.substring(start, position);
  }

  private Value readValue() throws LogFilterException {
    skipWhitespace();
    if (atEnd()) {
      throw new LogFilterException("syntax.missing-value", "Expected a value.");
    }
    if (peekIs('"')) {
      return readQuoted();
    }
    if (peekIs('/')) {
      return readRegex();
    }
    return readBare();
  }

  private Value readQuoted() throws LogFilterException {
    position++; // opening quote
    StringBuilder value = new StringBuilder();
    while (!atEnd()) {
      char character = source.charAt(position++);
      if (character == '"') {
        return new Value(value.toString(), true, false);
      }
      if (character == '\\' && !atEnd()) {
        char escaped = source.charAt(position++);
        if (escaped == '"' || escaped == '\\') {
          value.append(escaped);
        } else {
          value.append('\\').append(escaped);
        }
        continue;
      }
      value.append(character);
    }
    throw new LogFilterException("syntax.unterminated-quote", "Quoted value has no closing quote.");
  }

  private Value readRegex() throws LogFilterException {
    position++; // opening slash
    StringBuilder value = new StringBuilder();
    boolean escaped = false;
    while (!atEnd()) {
      char character = source.charAt(position++);
      if (escaped) {
        value.append('\\').append(character);
        escaped = false;
        continue;
      }
      if (character == '\\') {
        escaped = true;
        continue;
      }
      if (character == '/') {
        return new Value(value.toString(), false, true);
      }
      value.append(character);
    }
    throw new LogFilterException("syntax.unterminated-regex", "Regex value has no closing slash.");
  }

  private Value readBare() {
    int start = position;
    while (!atEnd()) {
      char character = peek();
      if (Character.isWhitespace(character) || character == ')' || character == '(') {
        break;
      }
      position++;
    }
    return new Value(source.substring(start, position), false, false);
  }

  /** One lexical value: its text plus whether it was quoted or written as a regex. */
  private static final class Value {
    private final String text;
    private final boolean quoted;
    private final boolean regex;

    private Value(String text, boolean quoted, boolean regex) {
      this.text = text;
      this.quoted = quoted;
      this.regex = regex;
    }
  }

  private String readComparison() {
    char first = source.charAt(position);
    if (first == '>' || first == '<') {
      position++;
      if (!atEnd() && peek() == '=') {
        position++;
        return first + "=";
      }
      return String.valueOf(first);
    }
    if (first == '=') {
      position++;
      if (!atEnd() && peek() == '=') {
        position++;
        return "==";
      }
      return "=";
    }
    return "";
  }

  private static boolean isComparisonStart(char character) {
    return character == '>' || character == '<' || character == '=';
  }

  private boolean consumeKeyword(String keyword) {
    skipWhitespace();
    int end = position + keyword.length();
    if (end > source.length()
        || !source.regionMatches(true, position, keyword, 0, keyword.length())) {
      return false;
    }
    if (end < source.length()) {
      char next = source.charAt(end);
      if (Character.isLetterOrDigit(next) || next == '_') {
        return false;
      }
    }
    position = end;
    return true;
  }

  private void skipWhitespace() {
    while (!atEnd() && Character.isWhitespace(source.charAt(position))) {
      position++;
    }
  }

  private boolean peekIs(char expected) {
    return !atEnd() && source.charAt(position) == expected;
  }

  private char peek() {
    return source.charAt(position);
  }

  private boolean atEnd() {
    return position >= source.length();
  }

  private static LogFilter combine(String operator, List<LogFilter> operands) {
    if (operands.size() == 1) {
      return operands.get(0);
    }
    return new BooleanFilter(operator, operands);
  }

  private static long parseDuration(String value) throws LogFilterException {
    Matcher matcher = DURATION.matcher(value);
    if (!matcher.matches()) {
      throw new LogFilterException("duration.invalid", "Relative duration needs a unit.");
    }
    long amount;
    try {
      amount = Long.parseLong(matcher.group(1));
    } catch (NumberFormatException overflow) {
      throw new LogFilterException("duration.invalid", "Relative duration is too large.");
    }
    String unit = matcher.group(2);
    long multiplier;
    if ("ms".equals(unit)) {
      multiplier = 1L;
    } else if ("s".equals(unit)) {
      multiplier = 1000L;
    } else if ("m".equals(unit)) {
      multiplier = 60L * 1000L;
    } else if ("h".equals(unit)) {
      multiplier = 60L * 60L * 1000L;
    } else {
      multiplier = 24L * 60L * 60L * 1000L;
    }
    long millis = amount * multiplier;
    if (millis > LogFilterLimits.MAX_DURATION_MILLIS) {
      throw new LogFilterException("duration.invalid", "Relative duration is too large.");
    }
    return millis;
  }

  private static Instant parseInstant(String value) throws LogFilterException {
    try {
      return java.time.OffsetDateTime.parse(
              value, java.time.format.DateTimeFormatter.ISO_OFFSET_DATE_TIME)
          .toInstant();
    } catch (DateTimeParseException invalid) {
      throw new LogFilterException(
          "timestamp.invalid", "Absolute time must be an ISO-8601 instant.");
    }
  }

  private static Pattern compileRegex(String body) throws LogFilterException {
    if (body.length() > LogFilterLimits.MAX_REGEX_LENGTH) {
      throw new LogFilterException("regex.too-long", "Regex body exceeds the declared limit.");
    }
    if (hasBackreference(body) || hasNestedQuantifier(body)) {
      throw new LogFilterException("regex.complexity", "Unsafe regex construct.");
    }
    try {
      return Pattern.compile(body);
    } catch (PatternSyntaxException invalid) {
      throw new LogFilterException("regex.invalid", "Regex is not valid.");
    }
  }

  private static boolean hasBackreference(String regex) {
    boolean escaped = false;
    boolean inClass = false;
    for (int index = 0; index < regex.length(); index++) {
      char character = regex.charAt(index);
      if (escaped) {
        if (!inClass && character >= '1' && character <= '9') {
          return true;
        }
        escaped = false;
        continue;
      }
      if (character == '\\') {
        escaped = true;
      } else if (character == '[') {
        inClass = true;
      } else if (character == ']') {
        inClass = false;
      }
    }
    return false;
  }

  /** Rejects a quantified group whose body is itself quantified, e.g. {@code ((a+)+)$}. */
  private static boolean hasNestedQuantifier(String regex) {
    Deque<Boolean> outerQuantified = new ArrayDeque<Boolean>();
    boolean inClass = false;
    boolean escaped = false;
    boolean currentQuantified = false;
    for (int index = 0; index < regex.length(); index++) {
      char character = regex.charAt(index);
      if (escaped) {
        escaped = false;
        continue;
      }
      if (character == '\\') {
        escaped = true;
        continue;
      }
      if (inClass) {
        if (character == ']') {
          inClass = false;
        }
        continue;
      }
      if (character == '[') {
        inClass = true;
      } else if (character == '(') {
        outerQuantified.push(Boolean.valueOf(currentQuantified));
        currentQuantified = false;
      } else if (character == ')') {
        boolean innerQuantified = currentQuantified;
        currentQuantified =
            outerQuantified.isEmpty() ? false : outerQuantified.pop().booleanValue();
        if (innerQuantified
            && index + 1 < regex.length()
            && isQuantifierStart(regex.charAt(index + 1))) {
          return true;
        }
        currentQuantified = true;
      } else if (isQuantifierStart(character)) {
        currentQuantified = true;
      }
    }
    return false;
  }

  private static boolean isQuantifierStart(char character) {
    return character == '+' || character == '*' || character == '{' || character == '?';
  }

  private enum Mode {
    LITERAL("literal"),
    QUOTED("quoted"),
    SUBSTRING("substring"),
    REGEX("regex");

    private final String wire;

    Mode(String wire) {
      this.wire = wire;
    }
  }

  private static Map<String, Object> node(String kind) {
    Map<String, Object> values = new LinkedHashMap<String, Object>();
    values.put("kind", kind);
    return values;
  }

  private static final class ComparisonFilter implements LogFilter {
    private final String operator;
    private final String value;
    private final LogLevel expected;

    private ComparisonFilter(String operator, String value) {
      this.operator = operator;
      this.value = value;
      this.expected = LogLevel.parse(value);
    }

    @Override
    public boolean matches(FilterEvent event, Instant now) {
      LogLevel actual = LogLevel.parse(event.level());
      if (actual == LogLevel.UNKNOWN || expected == LogLevel.UNKNOWN) {
        return false;
      }
      int comparison = Integer.compare(actual.ordinal(), expected.ordinal());
      if (">=".equals(operator)) {
        return comparison >= 0;
      }
      if ("<=".equals(operator)) {
        return comparison <= 0;
      }
      if (">".equals(operator)) {
        return comparison > 0;
      }
      if ("<".equals(operator)) {
        return comparison < 0;
      }
      return comparison == 0;
    }

    @Override
    public Map<String, Object> canonicalAst() {
      Map<String, Object> values = node("comparison");
      values.put("field", "level");
      values.put("operator", operator);
      values.put("value", value);
      return values;
    }
  }

  private static final class FieldFilter implements LogFilter {
    private final String field;
    private final Mode mode;
    private final String value;
    private final Pattern pattern;

    private FieldFilter(String field, Mode mode, String value, Pattern pattern) {
      this.field = field;
      this.mode = mode;
      this.value = value;
      this.pattern = pattern;
    }

    @Override
    public boolean matches(FilterEvent event, Instant now) {
      String actual;
      if ("logger".equals(field)) {
        actual = event.logger();
      } else if ("plugin".equals(field)) {
        actual = event.plugin();
      } else if ("thread".equals(field)) {
        actual = event.thread();
      } else {
        actual = event.text();
      }
      if (mode == Mode.REGEX) {
        return pattern != null && pattern.matcher(actual).find();
      }
      if (mode == Mode.SUBSTRING) {
        return actual.contains(value);
      }
      return actual.equals(value);
    }

    @Override
    public Map<String, Object> canonicalAst() {
      Map<String, Object> values = node("field");
      values.put("field", field);
      values.put("mode", mode.wire);
      values.put("value", value);
      return values;
    }
  }

  private static final class TimeFilter implements LogFilter {
    private final String field;
    private final String value;
    private final long durationMillis;
    private final Instant instant;

    private TimeFilter(String field, String value, long durationMillis, Instant instant) {
      this.field = field;
      this.value = value;
      this.durationMillis = durationMillis;
      this.instant = instant;
    }

    @Override
    public boolean matches(FilterEvent event, Instant now) {
      if ("since".equals(field)) {
        if (now == null) {
          return false;
        }
        return event.timestampMillis() >= now.toEpochMilli() - durationMillis;
      }
      return instant != null && event.timestampMillis() <= instant.toEpochMilli();
    }

    @Override
    public Map<String, Object> canonicalAst() {
      Map<String, Object> values = node("time");
      values.put("field", field);
      values.put("value", value);
      return values;
    }
  }

  private static final class BooleanFilter implements LogFilter {
    private final String operator;
    private final List<LogFilter> operands;

    private BooleanFilter(String operator, List<LogFilter> operands) {
      this.operator = operator;
      this.operands = Collections.unmodifiableList(new ArrayList<LogFilter>(operands));
    }

    @Override
    public boolean matches(FilterEvent event, Instant now) {
      if ("AND".equals(operator)) {
        for (LogFilter operand : operands) {
          if (!operand.matches(event, now)) {
            return false;
          }
        }
        return true;
      }
      for (LogFilter operand : operands) {
        if (operand.matches(event, now)) {
          return true;
        }
      }
      return false;
    }

    @Override
    public Map<String, Object> canonicalAst() {
      Map<String, Object> values = node("boolean");
      values.put("operator", operator);
      List<Map<String, Object>> children = new ArrayList<Map<String, Object>>();
      for (LogFilter operand : operands) {
        children.add(operand.canonicalAst());
      }
      values.put("operands", children);
      return values;
    }
  }

  private static final class NotFilter implements LogFilter {
    private final LogFilter operand;

    private NotFilter(LogFilter operand) {
      this.operand = operand;
    }

    @Override
    public boolean matches(FilterEvent event, Instant now) {
      return !operand.matches(event, now);
    }

    @Override
    public Map<String, Object> canonicalAst() {
      Map<String, Object> values = node("not");
      values.put("operand", operand.canonicalAst());
      return values;
    }
  }
}
