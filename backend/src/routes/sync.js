/**
 * Live Sync Routes
 * Public read-only state used by web and mobile clients to stay in step.
 */

const express = require('express');
const router = express.Router();
const { getSyncState } = require('../utils/sync');

/**
 * @route GET /api/sync/state
 * @desc Current change version (public, no personal data)
 * @access Public
 */
router.get('/state', (req, res) => {
  res.set('Cache-Control', 'no-store');
  res.json({ success: true, data: getSyncState() });
});

module.exports = router;
