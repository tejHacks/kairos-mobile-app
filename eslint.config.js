// https://docs.expo.dev/guides/using-eslint/
const { defineConfig } = require('eslint/config');
const expoConfig = require('eslint-config-expo/flat');

module.exports = defineConfig([
  expoConfig,
  {
    ignores: ['dist/*', 'android/*', 'ios/*'],
  },
  {
    // TypeScript already checks named imports, and this rule can't follow expo-notifications' `export *` chains.
    files: ['**/*.ts', '**/*.tsx'],
    rules: { 'import/namespace': 'off' },
  },
  {
    files: ['jest.setup.js', '__tests__/**'],
    languageOptions: { globals: { jest: 'readonly', require: 'readonly', module: 'writable' } },
  },
]);
