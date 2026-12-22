import { useEffect, useRef } from 'react';
import { io } from 'socket.io-client';

// Same API base as axios: VITE_API_URL or /api in development.
const API_BASE = (
  import.meta.env.VITE_API_URL ||
  (import.meta.env.PROD
    ? 'https://yadadri-stay-backend.onrender.com/api'
    : '/api')
).replace(/\/$/, '');
const isAbsolute = /^https?:\/\//i.test(API_BASE);
// Relative /api uses the page origin; the vite proxy / web server forwards it.
const SOCKET_URL = isAbsolute ? API_BASE.replace(/\/api$/, '') : undefined;
const STATE_URL = `${API_BASE}/sync/state`;

let socket = null;

const getSocket = () => {
  if (!socket) {
    socket = io(SOCKET_URL, {
      transports: ['websocket', 'polling'],
      reconnection: true,
      reconnectionDelay: 1500,
      reconnectionDelayMax: 10000,
    });
  }
  return socket;
};

const fetchSyncState = async () => {
  const res = await fetch(STATE_URL, { cache: 'no-store' });
  if (!res.ok) throw new Error('sync state failed');
  const json = await res.json();
  return json.data || {};
};

/**
 * Calls `refresh` silently when the server reports a data change.
 *
 * - Socket.IO pushes an event right after every write (instant).
 * - A light poll of /api/sync/state is a fallback (15s) and catches up
 *   after sleep, reconnect or when a socket cannot connect.
 * - Returning to the tab also refreshes.
 *
 * `entities` (optional) limits refresh to the given kinds of data,
 * e.g. ['booking', 'payment'] to avoid reloading forms on unrelated changes.
 */
export function useRealtime(refresh, { entities = null, pollMs = 7000, debounceMs = 350 } = {}) {
  const refreshRef = useRef(refresh);
  refreshRef.current = refresh;

  const entitiesKey = entities ? entities.join(',') : '';

  useEffect(() => {
    const wanted = entitiesKey ? entitiesKey.split(',') : null;
    let timer = null;
    let disposed = false;
    let lastSignature = null;

    const run = () => {
      if (disposed) return;
      timer = null;
      try {
        refreshRef.current?.();
      } catch (error) {
        console.error('Live refresh failed:', error);
      }
    };

    const schedule = () => {
      if (disposed) return;
      if (timer) clearTimeout(timer);
      timer = setTimeout(run, debounceMs);
    };

    const onEvent = (event) => {
      if (!event) return;
      if (wanted && event.entity && !wanted.includes(event.entity)) return;
      schedule();
    };

    const s = getSocket();
    s.on('data:changed', onEvent);

    const signatureOf = (data) => {
      if (wanted) {
        const times = data.entities || {};
        return wanted.map((name) => `${name}:${times[name] || 0}`).join('|');
      }
      return `${data.seq ?? 0}:${data.at ?? 0}`;
    };

    const checkState = async () => {
      try {
        const data = await fetchSyncState();
        const signature = signatureOf(data);
        if (lastSignature === null) {
          lastSignature = signature;
        } else if (signature !== lastSignature) {
          lastSignature = signature;
          schedule();
        }
      } catch (error) {
        // Offline or server waking up: the next poll or socket event catches up.
      }
    };

    s.on('connect', checkState);
    checkState();
    const interval = setInterval(checkState, pollMs);

    const onFocus = () => {
      checkState();
      schedule();
    };
    const onVisibility = () => {
      if (document.visibilityState === 'visible') onFocus();
    };
    window.addEventListener('focus', onFocus);
    document.addEventListener('visibilitychange', onVisibility);

    return () => {
      disposed = true;
      if (timer) clearTimeout(timer);
      clearInterval(interval);
      s.off('data:changed', onEvent);
      s.off('connect', checkState);
      window.removeEventListener('focus', onFocus);
      document.removeEventListener('visibilitychange', onVisibility);
    };
  }, [entitiesKey, pollMs, debounceMs]);
}
