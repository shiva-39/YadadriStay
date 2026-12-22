/**
 * File storage helper.
 * Uses Cloudinary when it is configured. Otherwise keeps the local disk file
 * and returns the URL served by Express at /uploads.
 */

const fs = require('fs');
const { uploadBuffer } = require('./cloudinary');
const { isCloudinaryConfigured, getFileUrl, getFileIdentifier } = require('../middleware/upload');

const readFileBuffer = async (file) => {
  if (file.buffer) return file.buffer;
  if (file.path) return fs.promises.readFile(file.path);
  throw new Error('Uploaded file has no data');
};

const localResult = (file) => ({
  url: getFileUrl(file),
  publicId: getFileIdentifier(file),
});

/**
 * Upload an image. `upload` receives the file buffer and returns a Cloudinary result.
 */
const canFallbackToLocal = (file) => Boolean(file.filename || file.path);

const storeImage = async (file, upload) => {
  if (isCloudinaryConfigured()) {
    try {
      const buffer = await readFileBuffer(file);
      const result = await upload(buffer);
      return { url: result.secure_url, publicId: result.public_id };
    } catch (error) {
      if (!canFallbackToLocal(file)) throw error;
      console.error('Cloudinary upload failed, saving locally:', error.message);
    }
  }
  const result = localResult(file);
  if (!result.url) throw new Error('Uploaded file could not be saved');
  return result;
};

/**
 * Upload any file (video/document) with options.
 */
const storeFile = async (file, options = {}) => {
  if (isCloudinaryConfigured()) {
    try {
      const buffer = await readFileBuffer(file);
      const result = await uploadBuffer(buffer, options);
      return { url: result.secure_url, publicId: result.public_id, raw: result };
    } catch (error) {
      if (!canFallbackToLocal(file)) throw error;
      console.error('Cloudinary upload failed, saving locally:', error.message);
    }
  }
  const result = localResult(file);
  if (!result.url) throw new Error('Uploaded file could not be saved');
  return result;
};

module.exports = {
  storeImage,
  storeFile,
  readFileBuffer,
};
