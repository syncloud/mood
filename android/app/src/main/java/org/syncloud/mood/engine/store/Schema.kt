package org.syncloud.mood.engine.store

object Schema {

    private const val SQL = """
CREATE TABLE IF NOT EXISTS settings (
	key TEXT PRIMARY KEY,
	value TEXT NOT NULL
);
CREATE TABLE IF NOT EXISTS tokens (
	id INTEGER PRIMARY KEY CHECK (id = 1),
	access_token TEXT NOT NULL,
	refresh_token TEXT NOT NULL,
	expires_at INTEGER NOT NULL
);
CREATE TABLE IF NOT EXISTS vectors (
	key TEXT PRIMARY KEY,
	vector BLOB NOT NULL,
	model TEXT NOT NULL,
	created_at INTEGER NOT NULL
);
CREATE TABLE IF NOT EXISTS vector_failures (
	key TEXT PRIMARY KEY,
	reason TEXT NOT NULL,
	failed_at INTEGER NOT NULL
);
CREATE TABLE IF NOT EXISTS library (
	uri TEXT PRIMARY KEY,
	name TEXT NOT NULL,
	artist TEXT NOT NULL,
	isrc TEXT NOT NULL,
	duration_ms INTEGER NOT NULL,
	added_at INTEGER NOT NULL,
	weight REAL NOT NULL,
	release_year INTEGER NOT NULL DEFAULT 0
);
CREATE TABLE IF NOT EXISTS events (
	id INTEGER PRIMARY KEY AUTOINCREMENT,
	uri TEXT NOT NULL,
	name TEXT NOT NULL,
	artist TEXT NOT NULL,
	kind TEXT NOT NULL,
	position_ms INTEGER NOT NULL,
	duration_ms INTEGER NOT NULL,
	at INTEGER NOT NULL,
	UNIQUE (uri, kind, at)
);
CREATE TABLE IF NOT EXISTS recommendations (
	uri TEXT PRIMARY KEY,
	name TEXT NOT NULL,
	artist TEXT NOT NULL,
	album TEXT NOT NULL,
	image_url TEXT NOT NULL,
	isrc TEXT NOT NULL,
	score REAL NOT NULL,
	reason TEXT NOT NULL,
	run_id TEXT NOT NULL,
	position INTEGER NOT NULL,
	created_at INTEGER NOT NULL
);
CREATE TABLE IF NOT EXISTS features (
	key TEXT PRIMARY KEY,
	relaxed REAL NOT NULL,
	aggressive REAL NOT NULL,
	happy REAL NOT NULL,
	sad REAL NOT NULL,
	danceability REAL NOT NULL,
	acoustic REAL NOT NULL,
	electronic REAL NOT NULL,
	instrumental REAL NOT NULL,
	created_at INTEGER NOT NULL
);
CREATE TABLE IF NOT EXISTS pool (
	uri TEXT PRIMARY KEY,
	name TEXT NOT NULL,
	artist TEXT NOT NULL,
	album TEXT NOT NULL,
	image_url TEXT NOT NULL,
	isrc TEXT NOT NULL,
	vector_key TEXT NOT NULL,
	via TEXT NOT NULL,
	updated_at INTEGER NOT NULL,
	release_year INTEGER NOT NULL DEFAULT 0
);
CREATE TABLE IF NOT EXISTS song_meta (
	uri TEXT PRIMARY KEY,
	deezer_id INTEGER NOT NULL,
	rank INTEGER NOT NULL,
	year INTEGER NOT NULL,
	checked_at INTEGER NOT NULL
);
CREATE TABLE IF NOT EXISTS mbids (
	key TEXT PRIMARY KEY,
	recording_mbid TEXT NOT NULL,
	artist_mbid TEXT NOT NULL,
	artist_name TEXT NOT NULL,
	updated_at INTEGER NOT NULL
);
"""

    val statements: List<String> = SQL.split(';').map { it.trim() }.filter { it.isNotEmpty() }
}
