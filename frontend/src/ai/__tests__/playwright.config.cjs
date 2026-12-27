const base = require('../../../playwright.config.cjs')

module.exports = {
  ...base,
  testDir: __dirname,
  testMatch: '**/*.browser.js',
  use: { ...base.use, ...(process.env.VOICE_TEST_CHANNEL ? { channel: process.env.VOICE_TEST_CHANNEL } : {}) },
}
