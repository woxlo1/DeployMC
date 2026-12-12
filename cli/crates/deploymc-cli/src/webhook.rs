//! HMAC-SHA256 verification for DeployMC webhook deliveries.
//!
//! The canonical scheme lives in `core` (`WebhookSignature`): the signed input is the decimal Unix
//! timestamp, a dot, and the exact request body bytes, and the header is
//! `X-DeployMC-Signature: t=<unix-seconds>,v1=<lowercase hex>`. Verification uses a constant-time
//! comparison and rejects timestamps outside a bounded replay window.
//!
//! This sample uses only the Rust standard library, so it includes a small SHA-256/HMAC-SHA256
//! implementation. Production consumers should prefer a reviewed cryptography crate.

/// Header carrying the timestamp and signature.
pub const HEADER: &str = "X-DeployMC-Signature";
/// Minimum secret length accepted by the canonical scheme.
pub const MIN_SECRET_BYTES: usize = 32;
/// Default replay window in seconds.
pub const DEFAULT_TOLERANCE_SECONDS: i64 = 300;
const MAX_HEADER_LENGTH: usize = 256;

/// Errors returned when a signature cannot be produced.
#[derive(Debug, PartialEq, Eq)]
pub enum WebhookSignatureError {
    /// The secret is shorter than [`MIN_SECRET_BYTES`].
    ShortSecret,
}

/// Returns the signature header for `body` at `timestamp_seconds`.
pub fn sign(
    secret: &[u8],
    timestamp_seconds: i64,
    body: &[u8],
) -> Result<String, WebhookSignatureError> {
    if secret.len() < MIN_SECRET_BYTES {
        return Err(WebhookSignatureError::ShortSecret);
    }
    let digest = hmac_sha256(secret, &signed_input(timestamp_seconds, body));
    Ok(format!("t={timestamp_seconds},v1={}", hex(&digest)))
}

/// Verifies `header` against `body` using the default replay window.
pub fn verify(secret: &[u8], header: &str, body: &[u8], now_seconds: i64) -> bool {
    verify_with_tolerance(secret, header, body, now_seconds, DEFAULT_TOLERANCE_SECONDS)
}

/// Verifies `header` against `body`.
///
/// Returns `false` for a short secret, a malformed or oversized header, a timestamp outside the
/// replay window, or a signature mismatch. The comparison is constant time.
pub fn verify_with_tolerance(
    secret: &[u8],
    header: &str,
    body: &[u8],
    now_seconds: i64,
    tolerance_seconds: i64,
) -> bool {
    if secret.len() < MIN_SECRET_BYTES || header.len() > MAX_HEADER_LENGTH || tolerance_seconds < 0
    {
        return false;
    }

    let mut timestamp: Option<i64> = None;
    let mut signature: Option<&str> = None;
    for part in header.split(',') {
        let Some((key, value)) = part.split_once('=') else {
            return false;
        };
        if key.is_empty() {
            return false;
        }
        match key {
            "t" => {
                if timestamp.is_some() {
                    return false;
                }
                match value.parse::<i64>() {
                    Ok(parsed) => timestamp = Some(parsed),
                    Err(_) => return false,
                }
            }
            "v1" => {
                if signature.is_some() {
                    return false;
                }
                signature = Some(value);
            }
            _ => return false,
        }
    }

    let (Some(timestamp), Some(signature)) = (timestamp, signature) else {
        return false;
    };
    if now_seconds.abs_diff(timestamp) > tolerance_seconds as u64 {
        return false;
    }

    let expected = hex(&hmac_sha256(secret, &signed_input(timestamp, body)));
    constant_time_eq(expected.as_bytes(), signature.as_bytes())
}

fn signed_input(timestamp_seconds: i64, body: &[u8]) -> Vec<u8> {
    let mut input = timestamp_seconds.to_string().into_bytes();
    input.push(b'.');
    input.extend_from_slice(body);
    input
}

/// Compares two byte slices without an early exit on the first mismatch.
fn constant_time_eq(left: &[u8], right: &[u8]) -> bool {
    if left.len() != right.len() {
        return false;
    }
    let mut difference = 0u8;
    for (a, b) in left.iter().zip(right) {
        difference |= a ^ b;
    }
    difference == 0
}

fn hex(bytes: &[u8]) -> String {
    const DIGITS: &[u8; 16] = b"0123456789abcdef";
    let mut out = String::with_capacity(bytes.len() * 2);
    for byte in bytes {
        out.push(DIGITS[(byte >> 4) as usize] as char);
        out.push(DIGITS[(byte & 0x0f) as usize] as char);
    }
    out
}

fn hmac_sha256(key: &[u8], message: &[u8]) -> [u8; 32] {
    const BLOCK: usize = 64;
    let mut key_block = [0u8; BLOCK];
    if key.len() > BLOCK {
        key_block[..32].copy_from_slice(&sha256(key));
    } else {
        key_block[..key.len()].copy_from_slice(key);
    }

    let mut inner = Vec::with_capacity(BLOCK + message.len());
    inner.extend(key_block.iter().map(|byte| byte ^ 0x36));
    inner.extend_from_slice(message);
    let inner_hash = sha256(&inner);

    let mut outer = Vec::with_capacity(BLOCK + inner_hash.len());
    outer.extend(key_block.iter().map(|byte| byte ^ 0x5c));
    outer.extend_from_slice(&inner_hash);
    sha256(&outer)
}

const K: [u32; 64] = [
    0x428a2f98, 0x71374491, 0xb5c0fbcf, 0xe9b5dba5, 0x3956c25b, 0x59f111f1, 0x923f82a4, 0xab1c5ed5,
    0xd807aa98, 0x12835b01, 0x243185be, 0x550c7dc3, 0x72be5d74, 0x80deb1fe, 0x9bdc06a7, 0xc19bf174,
    0xe49b69c1, 0xefbe4786, 0x0fc19dc6, 0x240ca1cc, 0x2de92c6f, 0x4a7484aa, 0x5cb0a9dc, 0x76f988da,
    0x983e5152, 0xa831c66d, 0xb00327c8, 0xbf597fc7, 0xc6e00bf3, 0xd5a79147, 0x06ca6351, 0x14292967,
    0x27b70a85, 0x2e1b2138, 0x4d2c6dfc, 0x53380d13, 0x650a7354, 0x766a0abb, 0x81c2c92e, 0x92722c85,
    0xa2bfe8a1, 0xa81a664b, 0xc24b8b70, 0xc76c51a3, 0xd192e819, 0xd6990624, 0xf40e3585, 0x106aa070,
    0x19a4c116, 0x1e376c08, 0x2748774c, 0x34b0bcb5, 0x391c0cb3, 0x4ed8aa4a, 0x5b9cca4f, 0x682e6ff3,
    0x748f82ee, 0x78a5636f, 0x84c87814, 0x8cc70208, 0x90befffa, 0xa4506ceb, 0xbef9a3f7, 0xc67178f2,
];

#[allow(clippy::needless_range_loop)]
fn sha256(data: &[u8]) -> [u8; 32] {
    let mut state: [u32; 8] = [
        0x6a09e667, 0xbb67ae85, 0x3c6ef372, 0xa54ff53a, 0x510e527f, 0x9b05688c, 0x1f83d9ab,
        0x5be0cd19,
    ];

    let mut message = data.to_vec();
    let bit_len = (data.len() as u64).wrapping_mul(8);
    message.push(0x80);
    while message.len() % 64 != 56 {
        message.push(0);
    }
    message.extend_from_slice(&bit_len.to_be_bytes());

    for chunk in message.chunks_exact(64) {
        let mut schedule = [0u32; 64];
        for i in 0..16 {
            schedule[i] = u32::from_be_bytes([
                chunk[4 * i],
                chunk[4 * i + 1],
                chunk[4 * i + 2],
                chunk[4 * i + 3],
            ]);
        }
        for i in 16..64 {
            let s0 = schedule[i - 15].rotate_right(7)
                ^ schedule[i - 15].rotate_right(18)
                ^ (schedule[i - 15] >> 3);
            let s1 = schedule[i - 2].rotate_right(17)
                ^ schedule[i - 2].rotate_right(19)
                ^ (schedule[i - 2] >> 10);
            schedule[i] = schedule[i - 16]
                .wrapping_add(s0)
                .wrapping_add(schedule[i - 7])
                .wrapping_add(s1);
        }

        let mut a = state[0];
        let mut b = state[1];
        let mut c = state[2];
        let mut d = state[3];
        let mut e = state[4];
        let mut f = state[5];
        let mut g = state[6];
        let mut h = state[7];

        for i in 0..64 {
            let s1 = e.rotate_right(6) ^ e.rotate_right(11) ^ e.rotate_right(25);
            let ch = (e & f) ^ ((!e) & g);
            let temp1 = h
                .wrapping_add(s1)
                .wrapping_add(ch)
                .wrapping_add(K[i])
                .wrapping_add(schedule[i]);
            let s0 = a.rotate_right(2) ^ a.rotate_right(13) ^ a.rotate_right(22);
            let maj = (a & b) ^ (a & c) ^ (b & c);
            let temp2 = s0.wrapping_add(maj);

            h = g;
            g = f;
            f = e;
            e = d.wrapping_add(temp1);
            d = c;
            c = b;
            b = a;
            a = temp1.wrapping_add(temp2);
        }

        state[0] = state[0].wrapping_add(a);
        state[1] = state[1].wrapping_add(b);
        state[2] = state[2].wrapping_add(c);
        state[3] = state[3].wrapping_add(d);
        state[4] = state[4].wrapping_add(e);
        state[5] = state[5].wrapping_add(f);
        state[6] = state[6].wrapping_add(g);
        state[7] = state[7].wrapping_add(h);
    }

    let mut digest = [0u8; 32];
    for (i, word) in state.iter().enumerate() {
        digest[4 * i..4 * i + 4].copy_from_slice(&word.to_be_bytes());
    }
    digest
}

#[cfg(test)]
mod tests {
    use super::{
        constant_time_eq, hex, sha256, sign, verify, verify_with_tolerance, WebhookSignatureError,
        DEFAULT_TOLERANCE_SECONDS,
    };

    // Shared fixed vector used by every language sample in this repository.
    const SECRET: &[u8] = b"0123456789abcdef0123456789abcdef";
    const TIMESTAMP: i64 = 1_800_000_000;
    const BODY: &[u8] = b"{\"event\":\"deployment.state\"}";
    const EXPECTED_HEX: &str = "1e838eb79ec22fe86136dadacc6ae8bc6e3d1b82118933dd8460ce71684939f3";

    fn expected_header() -> String {
        format!("t={TIMESTAMP},v1={EXPECTED_HEX}")
    }

    #[test]
    fn sha256_matches_known_vectors() {
        assert_eq!(
            hex(&sha256(b"")),
            "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855"
        );
        assert_eq!(
            hex(&sha256(b"abc")),
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"
        );
        assert_eq!(
            hex(&sha256(
                b"abcdbcdecdefdefgefghfghighijhijkijkljklmklmnlmnomnopnopq"
            )),
            "248d6a61d20638b8e5c026930c3e6039a33ce45964ff2167f6ecedd419db06c1"
        );
        // More than one 64-byte block.
        assert_eq!(
            hex(&sha256(&[b'a'; 1000])),
            "41edece42d63e8d9bf515a9ba6932e1c20cbc9f5a5d134645adb5db1b9737ea3"
        );
    }

    #[test]
    fn signs_the_shared_vector() {
        assert_eq!(sign(SECRET, TIMESTAMP, BODY), Ok(expected_header()));
    }

    #[test]
    fn verifies_the_shared_vector() {
        assert!(verify(SECRET, &expected_header(), BODY, TIMESTAMP));
    }

    #[test]
    fn accepts_the_replay_window_boundary() {
        assert!(verify(
            SECRET,
            &expected_header(),
            BODY,
            TIMESTAMP - DEFAULT_TOLERANCE_SECONDS
        ));
        assert!(verify(
            SECRET,
            &expected_header(),
            BODY,
            TIMESTAMP + DEFAULT_TOLERANCE_SECONDS
        ));
    }

    #[test]
    fn rejects_a_tampered_body() {
        assert!(!verify(
            SECRET,
            &expected_header(),
            b"{\"event\":\"other.state\"}",
            TIMESTAMP
        ));
    }

    #[test]
    fn rejects_a_wrong_secret() {
        assert!(!verify(
            b"fedcba9876543210fedcba9876543210",
            &expected_header(),
            BODY,
            TIMESTAMP
        ));
    }

    #[test]
    fn rejects_a_short_secret() {
        assert!(!verify(b"too-short", &expected_header(), BODY, TIMESTAMP));
        assert_eq!(
            sign(b"too-short", TIMESTAMP, BODY),
            Err(WebhookSignatureError::ShortSecret)
        );
    }

    #[test]
    fn rejects_a_timestamp_outside_the_window() {
        assert!(!verify(
            SECRET,
            &expected_header(),
            BODY,
            TIMESTAMP - DEFAULT_TOLERANCE_SECONDS - 1
        ));
        assert!(!verify(
            SECRET,
            &expected_header(),
            BODY,
            TIMESTAMP + DEFAULT_TOLERANCE_SECONDS + 1
        ));
    }

    #[test]
    fn rejects_malformed_headers() {
        let oversized = format!("t={},v1={EXPECTED_HEX}", "1".repeat(300));
        let uppercase = format!("t={TIMESTAMP},v1={}", EXPECTED_HEX.to_uppercase());
        let malformed = [
            String::new(),
            EXPECTED_HEX.to_owned(),
            format!("v1={EXPECTED_HEX}"),
            format!("t={TIMESTAMP}"),
            format!("t={TIMESTAMP},v1={EXPECTED_HEX},v1={EXPECTED_HEX}"),
            format!("t={TIMESTAMP},t={TIMESTAMP},v1={EXPECTED_HEX}"),
            format!("t={TIMESTAMP},v1={EXPECTED_HEX},v0=deadbeef"),
            format!("t=not-a-number,v1={EXPECTED_HEX}"),
            format!("t={TIMESTAMP};v1={EXPECTED_HEX}"),
            oversized,
            uppercase,
        ];
        for header in malformed {
            assert!(
                !verify(SECRET, &header, BODY, TIMESTAMP),
                "expected rejection for {header}"
            );
        }
    }

    #[test]
    fn rejects_a_negative_tolerance() {
        assert!(!verify_with_tolerance(
            SECRET,
            &expected_header(),
            BODY,
            TIMESTAMP,
            -1
        ));
    }

    #[test]
    fn constant_time_comparison_matches_equality() {
        assert!(constant_time_eq(b"same", b"same"));
        assert!(!constant_time_eq(b"same", b"diff"));
        assert!(!constant_time_eq(b"short", b"longer"));
    }
}
