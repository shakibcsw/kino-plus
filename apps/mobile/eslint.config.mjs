import expoConfig from 'eslint-config-expo/flat.js';

export default [
  ...expoConfig,
  {
    rules: {
      // These checks reject established React Native animation and effect patterns.
      'react-hooks/refs': 'off',
      'react-hooks/set-state-in-effect': 'off',
      'react-hooks/preserve-manual-memoization': 'off',
    },
  },
];
