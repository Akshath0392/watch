import '@testing-library/jest-dom';

// jsdom doesn't implement matchMedia
Object.defineProperty(window, 'matchMedia', {
  writable: true,
  value: (query: string) => ({
    matches: false,
    media: query,
    onchange: null,
    addListener: () => {},
    removeListener: () => {},
    addEventListener: () => {},
    removeEventListener: () => {},
    dispatchEvent: () => false,
  }),
});

// jsdom resets localStorage on hash navigation — provide a persistent mock
const _localStore: Record<string, string> = {};
const localStorageMock: Storage = {
  getItem: (key) => _localStore[key] ?? null,
  setItem: (key, value) => { _localStore[key] = value; },
  removeItem: (key) => { delete _localStore[key]; },
  clear: () => { Object.keys(_localStore).forEach(k => delete _localStore[k]); },
  key: (i) => Object.keys(_localStore)[i] ?? null,
  get length() { return Object.keys(_localStore).length; },
};
Object.defineProperty(window, 'localStorage', { value: localStorageMock, writable: false });
