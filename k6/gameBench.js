import http from 'k6/http';
import {check} from 'k6';

export const options = {
    summaryTrendStats: ['avg', 'min', 'med', 'max', 'p(90)', 'p(95)', 'p(99)'],
    stages: [
        {duration: '20s', target: 20},   // 20초 동안 사용자 0 → 20명
        {duration: '30s', target: 200},  // 30초 동안 20 → 200명
        {duration: '1m', target: 200},  // 1분 동안 200명 유지
        {duration: '10s', target: 0},    // 10초 동안 200 → 0명
    ],
};

export default function () {
    const res = http.get(__ENV.URL);
    check(res, {'status 200': (r) => r.status === 200});
}