import { test } from 'node:test';
import assert from 'node:assert/strict';

import { API_BASE_URL } from '../src/js/config.js';
import { deleteResume } from '../src/js/api/resume-api.js';

// resume-api.js goes through http.js, which only needs localStorage, location and fetch.
Object.defineProperty(globalThis, 'localStorage', {
  configurable: true,
  value: { getItem: () => null, setItem: () => {}, removeItem: () => {} },
});
globalThis.location = { replace: () => {} };

test('deleteResume deletes that version; the id is encoded', async () => {
  const calls = [];
  globalThis.fetch = async (url, init) => {
    calls.push([init.method, url]);
    return new Response(null, { status: 204 });
  };

  assert.equal(await deleteResume('a/b'), null);
  assert.deepEqual(calls, [['DELETE', `${API_BASE_URL}/resumes/a%2Fb`]]);
});
