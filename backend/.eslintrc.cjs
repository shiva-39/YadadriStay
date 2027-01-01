module.exports = {
  root: true,
  env: {
    node: true,
    es2022: true,
    jest: true,
  },
  parserOptions: {
    ecmaVersion: 2022,
    sourceType: 'commonjs',
  },
  extends: ['eslint:recommended'],
  rules: {
    'no-unused-vars': ['warn', { args: 'none', caughtErrors: 'none', varsIgnorePattern: '^_' }],
    'no-console': 'off',
    'no-case-declarations': 'off',
    'no-empty': 'off',
    'no-constant-condition': 'off',
    'no-prototype-builtins': 'off',
    'no-useless-escape': 'warn',
  },
};
