/**
 * Live Sync utility
 *
 * Keeps every client (admin web, owner web, customer web, Android apps)
 * in step. Every successful write request and every background change
 * bumps a small version state and is pushed to all connected sockets.
 *
 * The event payload has no personal data: only the kind of data that
 * changed, the action and the time. Clients refetch through their normal
 * authenticated API calls.
 */

// Path / keyword -> entity name used by clients.
const ENTITY_RULES = [
  [/^\/api\/(auth|sync|upload|activity-logs)\b/i, null],
  [/offline/i, 'offline_booking'],
  [/categor/i, 'room_category'],
  [/booking/i, 'booking'],
  [/payment/i, 'payment'],
  [/inventory/i, 'inventory'],
  [/review/i, 'review'],
  [/complaint/i, 'complaint'],
  [/transport/i, 'transport'],
  [/settlement/i, 'settlement'],
  [/notification/i, 'notification'],
  [/setting/i, 'settings'],
  [/\/lodges?\b/i, 'lodge'],
  [/\/rooms?\b/i, 'room_category'],
  [/\/users?\b|\/profile\b/i, 'user'],
];

let sequence = 0;
let lastChangedAt = 0;
const entityTimes = {};

const entityForPath = (path = '') => {
  const clean = String(path).split('?')[0];
  for (const [pattern, entity] of ENTITY_RULES) {
    if (pattern.test(clean)) return entity;
  }
  return 'all';
};

const actionForMethod = (method = '') => {
  switch (String(method).toUpperCase()) {
    case 'POST':
      return 'created';
    case 'DELETE':
      return 'deleted';
    default:
      return 'updated';
  }
};

/**
 * Record a change and push it to every connected client.
 */
const emitChange = (io, entity = 'all', action = 'updated') => {
  sequence += 1;
  lastChangedAt = Date.now();
  if (entity) entityTimes[entity] = lastChangedAt;

  const payload = { entity, action, at: lastChangedAt, seq: sequence };

  if (io) {
    io.emit('data:changed', payload);
  }
  return payload;
};

/**
 * Current version state. Clients poll this as a fallback when a socket
 * is not connected or a change happened while the client was offline.
 */
const getSyncState = () => ({
  seq: sequence,
  at: lastChangedAt,
  entities: { ...entityTimes },
});

/**
 * Express middleware: broadcast a change after every successful write.
 */
const trackChanges = (req, res, next) => {
  if (!['POST', 'PUT', 'PATCH', 'DELETE'].includes(req.method)) {
    return next();
  }

  const entity = entityForPath(req.originalUrl || req.url);
  if (!entity) {
    return next();
  }

  res.on('finish', () => {
    if (res.statusCode >= 200 && res.statusCode < 400) {
      try {
        emitChange(req.app.get('io'), entity, actionForMethod(req.method));
      } catch (error) {
        console.error('Sync broadcast failed:', error.message);
      }
    }
  });

  next();
};

module.exports = {
  emitChange,
  getSyncState,
  trackChanges,
  entityForPath,
};
