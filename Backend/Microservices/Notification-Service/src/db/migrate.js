import { readFile } from 'node:fs/promises';
import { fileURLToPath } from 'node:url';
import mysql from 'mysql2/promise';

export async function initializeDatabase(settings, logger = console) {
  if (!/^[A-Za-z0-9_]+$/.test(settings.database.name)) {
    throw new Error('DB_NAME may contain only letters, digits, and underscores.');
  }
  const ssl = await createSslOptions(settings.database);

  if (settings.database.createDatabase) {
    const connection = await mysql.createConnection({
      host: settings.database.host,
      port: settings.database.port,
      user: settings.database.bootstrapUser,
      password: settings.database.bootstrapPassword,
      ssl,
      connectTimeout: 5000
    });
    try {
      await connection.query(
        `CREATE DATABASE IF NOT EXISTS \`${settings.database.name}\` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci`
      );
    } finally {
      await connection.end();
    }
  }

  const pool = mysql.createPool({
    host: settings.database.host,
    port: settings.database.port,
    user: settings.database.user,
    password: settings.database.password,
    database: settings.database.name,
    ssl,
    waitForConnections: true,
    connectionLimit: 10,
    queueLimit: 0,
    dateStrings: false,
    supportBigNumbers: true,
    bigNumberStrings: true
  });

  try {
    await pool.query('SELECT 1');
    await runMigrations(pool, logger);
    logger.info(`MySQL connected; schema ${settings.database.name} is ready.`);
    return pool;
  } catch (error) {
    await pool.end();
    throw error;
  }
}

async function createSslOptions(database) {
  if (!database.ssl) return undefined;
  const options = { rejectUnauthorized: true };
  if (database.sslCa) options.ca = await readFile(database.sslCa);
  return options;
}

export async function runMigrations(pool, logger = console) {
  await pool.query(`
    CREATE TABLE IF NOT EXISTS notification_schema_migrations (
      version VARCHAR(100) NOT NULL PRIMARY KEY,
      applied_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  `);

  const migrations = [
    '001_initial_schema',
    '002_order_lifecycle'
  ];
  for (const version of migrations) {
    const [rows] = await pool.execute(
      'SELECT version FROM notification_schema_migrations WHERE version = ?',
      [version]
    );
    if (rows.length > 0) continue;

    const migration = await readFile(
      fileURLToPath(new URL(`./migrations/${version}.sql`, import.meta.url)),
      'utf8'
    );
    for (const statement of migration.split(';').map((part) => part.trim()).filter(Boolean)) {
      await pool.query(statement);
    }
    await pool.execute(
      'INSERT INTO notification_schema_migrations (version) VALUES (?)',
      [version]
    );
    logger.info(`Applied database migration ${version}.`);
  }
}
