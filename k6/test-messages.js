import { check, sleep } from 'k6';

import http from 'k6/http';

export let options = {
  vus: 1,
  iterations: 100
};

const BASE_URL = 'http://localhost:8080';

export default function () {
  const now = new Date().toISOString();

  const ids = ['123', '321'];
  const randomId = ids[Math.floor(Math.random() * ids.length)];

  const res = http.get(`${BASE_URL}/messages`, {
    headers: {
      'X-Request-ID': randomId
    }
  });

  console.log(`[${now}] Response status: ${res.status} | Body: ${res.body.substring(0, 100)} : 'no body...'`);

  check(res, {
    'status is 200': (r) => r.status >= 200 && r.status < 300,
  });

//   sleep(1);
}