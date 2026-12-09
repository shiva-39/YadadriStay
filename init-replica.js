const { MongoClient } = require('mongodb');

async function initReplicaSet() {
  const client = new MongoClient('mongodb://localhost:27017');
  try {
    await client.connect();
    await client.db('admin').command({
      replSetInitiate: {
        _id: 'rs0',
        members: [{ _id: 0, host: 'localhost:27017' }]
      }
    });
    console.log('Replica set initialized successfully');
  } catch (err) {
    if (err.codeName === 'AlreadyInitialized') {
      console.log('Replica set already initialized');
    } else {
      console.error('Error:', err.message);
    }
  } finally {
    await client.close();
  }
}

initReplicaSet();