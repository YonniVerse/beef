#!/usr/bin/env php
<?php
declare(strict_types=1);

const MAGIC = 'BEEFBAK1';
const CHUNK_SIZE = 65536;
const MAX_RECORD = 1048576;
const ITERATIONS = 200000;

function fail(string $message): never
{
    fwrite(STDERR, $message . "\n");
    exit(1);
}

function passphrase(): string
{
    $pass = getenv('BACKUP_PASSPHRASE');
    if ($pass === false || $pass === '') {
        fail('Mot de passe de sauvegarde manquant.');
    }
    return $pass;
}

function openStreams(): array
{
    $in = fopen('php://stdin', 'rb');
    $out = fopen('php://stdout', 'wb');
    if ($in === false || $out === false) {
        fail('Flux standard indisponible.');
    }
    return [$in, $out];
}

function writeAll($out, string $data): void
{
    if ($data !== '' && fwrite($out, $data) !== strlen($data)) {
        fail('Écriture impossible.');
    }
}

function readExact($stream, int $length): string|false
{
    $data = '';
    while (strlen($data) < $length) {
        $chunk = fread($stream, $length - strlen($data));
        if ($chunk === false) {
            return false;
        }
        if ($chunk === '') {
            if (feof($stream)) {
                return false;
            }
            continue;
        }
        $data .= $chunk;
    }
    return $data;
}

function encryptStream($in, $out, string $pass): void
{
    $salt = random_bytes(16);
    $key = hash_pbkdf2('sha256', $pass, $salt, ITERATIONS, 32, true);
    [$state, $header] = sodium_crypto_secretstream_xchacha20poly1305_init_push($key);
    writeAll($out, MAGIC . $salt . $header);
    while (true) {
        $chunk = fread($in, CHUNK_SIZE);
        if ($chunk === false) {
            fail('Lecture impossible.');
        }
        $isFinal = feof($in);
        $tag = $isFinal
            ? SODIUM_CRYPTO_SECRETSTREAM_XCHACHA20POLY1305_TAG_FINAL
            : SODIUM_CRYPTO_SECRETSTREAM_XCHACHA20POLY1305_TAG_MESSAGE;
        $cipher = sodium_crypto_secretstream_xchacha20poly1305_push($state, $chunk, '', $tag);
        writeAll($out, pack('N', strlen($cipher)) . $cipher);
        if ($isFinal) {
            return;
        }
    }
}

function decryptRecord($in, &$state, $out): bool
{
    $lengthBytes = readExact($in, 4);
    if ($lengthBytes === false) {
        fail('Fichier de sauvegarde tronqué ou altéré.');
    }
    $length = unpack('N', $lengthBytes)[1];
    if ($length > MAX_RECORD) {
        fail('Fichier de sauvegarde invalide ou altéré.');
    }
    $cipher = readExact($in, $length);
    if ($cipher === false) {
        fail('Fichier de sauvegarde tronqué ou altéré.');
    }
    $chunk = sodium_crypto_secretstream_xchacha20poly1305_pull($state, $cipher);
    if ($chunk === false) {
        fail('Fichier de sauvegarde invalide ou altéré.');
    }
    [$plain, $tag] = $chunk;
    writeAll($out, $plain);
    if ($tag === SODIUM_CRYPTO_SECRETSTREAM_XCHACHA20POLY1305_TAG_FINAL) {
        return true;
    }
    if ($tag !== SODIUM_CRYPTO_SECRETSTREAM_XCHACHA20POLY1305_TAG_MESSAGE) {
        fail('Fichier de sauvegarde invalide ou altéré.');
    }
    return false;
}

function decryptStream($in, $out, string $pass): void
{
    $prefixSize = strlen(MAGIC) + 16 + SODIUM_CRYPTO_SECRETSTREAM_XCHACHA20POLY1305_HEADERBYTES;
    $prefix = readExact($in, $prefixSize);
    if ($prefix === false || substr($prefix, 0, strlen(MAGIC)) !== MAGIC) {
        fail('Fichier de sauvegarde invalide ou altéré.');
    }
    $salt = substr($prefix, strlen(MAGIC), 16);
    $header = substr($prefix, strlen(MAGIC) + 16);
    $key = hash_pbkdf2('sha256', $pass, $salt, ITERATIONS, 32, true);
    $state = sodium_crypto_secretstream_xchacha20poly1305_init_pull($header, $key);
    if ($state === false) {
        fail('Fichier de sauvegarde invalide ou altéré.');
    }
    do {
        $isFinished = decryptRecord($in, $state, $out);
    } while (!$isFinished);
    if (fread($in, 1) !== '') {
        fail('Fichier de sauvegarde invalide ou altéré.');
    }
}

function queryEnvironment(string $query): array
{
    $map = [
        'sslmode' => 'PGSSLMODE',
        'channel_binding' => 'PGCHANNELBINDING',
        'connect_timeout' => 'PGCONNECT_TIMEOUT',
        'application_name' => 'PGAPPNAME',
        'options' => 'PGOPTIONS',
        'target_session_attrs' => 'PGTARGETSESSIONATTRS',
    ];
    $env = [];
    foreach ($query === '' ? [] : explode('&', $query) as $pair) {
        [$key, $value] = array_pad(explode('=', $pair, 2), 2, '');
        $key = rawurldecode($key);
        if (isset($map[$key])) {
            $env[$map[$key]] = rawurldecode($value);
        }
    }
    return $env;
}

function connectionEnvironment(string $url): array
{
    $parts = parse_url($url);
    $schemes = ['postgres', 'postgresql'];
    if ($parts === false || !isset($parts['scheme'], $parts['host'])
        || !in_array(strtolower($parts['scheme']), $schemes, true)) {
        fail('SOURCE_DATABASE_URL invalide.');
    }
    $env = ['PGHOST' => rawurldecode(trim($parts['host'], '[]'))];
    if (isset($parts['port'])) {
        $env['PGPORT'] = (string) $parts['port'];
    }
    if (isset($parts['user'])) {
        $env['PGUSER'] = rawurldecode($parts['user']);
    }
    if (isset($parts['pass'])) {
        $env['PGPASSWORD'] = rawurldecode($parts['pass']);
    }
    $path = ltrim($parts['path'] ?? '', '/');
    if ($path !== '') {
        $env['PGDATABASE'] = rawurldecode($path);
    }
    return array_merge($env, queryEnvironment($parts['query'] ?? ''));
}

function printEnvironment(string $url): void
{
    foreach (connectionEnvironment($url) as $name => $value) {
        echo 'export ', $name, '=', escapeshellarg($value), "\n";
    }
}

function main(array $argv): void
{
    $mode = $argv[1] ?? '';
    if ($mode === 'url') {
        $url = getenv('SOURCE_DATABASE_URL');
        if ($url === false || $url === '') {
            fail('SOURCE_DATABASE_URL manquante.');
        }
        printEnvironment($url);
        return;
    }
    if ($mode !== 'encrypt' && $mode !== 'decrypt') {
        fail('Usage : backup-crypto.php encrypt|decrypt|url');
    }
    $pass = passphrase();
    [$in, $out] = openStreams();
    if ($mode === 'encrypt') {
        encryptStream($in, $out, $pass);
    } else {
        decryptStream($in, $out, $pass);
    }
}

main($argv);
