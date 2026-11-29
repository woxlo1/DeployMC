const USER_FACING_ATTRIBUTES = new Set([
  'alt',
  'aria-description',
  'aria-label',
  'placeholder',
  'title',
]);

const WORD_PATTERN = /[A-Za-zÀ-ÖØ-öø-ÿ]{2,}/gu;
const CATALOG_KEY_PATTERN = /^[a-z][a-zA-Z0-9.]*$/;

function looksLikeProse(value) {
  const text = value.trim();
  if (text.length < 8 || CATALOG_KEY_PATTERN.test(text)) {
    return false;
  }
  const words = text.match(WORD_PATTERN) ?? [];
  return words.length >= 2;
}

function reportIfProse(context, node, value) {
  if (typeof value === 'string' && looksLikeProse(value)) {
    context.report({ node, messageId: 'hardCoded' });
  }
}

export const noHardCodedUiString = {
  meta: {
    type: 'problem',
    docs: {
      description: 'Require user-facing JSX text to come from an i18n catalog',
    },
    messages: {
      hardCoded: 'User-facing text must come from an i18n catalog.',
    },
    schema: [],
  },
  create(context) {
    return {
      JSXText(node) {
        reportIfProse(context, node, node.value);
      },
      JSXAttribute(node) {
        if (!USER_FACING_ATTRIBUTES.has(node.name.name)) {
          return;
        }
        const value = node.value;
        if (value !== null && value.type === 'Literal') {
          reportIfProse(context, value, value.value);
        }
      },
      JSXExpressionContainer(node) {
        const expression = node.expression;
        if (expression.type === 'Literal') {
          reportIfProse(context, expression, expression.value);
        }
      },
    };
  },
};

export default {
  rules: {
    'no-hard-coded-ui-string': noHardCodedUiString,
  },
};
