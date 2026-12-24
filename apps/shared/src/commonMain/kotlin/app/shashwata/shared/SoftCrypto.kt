package app.shashwata.shared

/**
 * PBKDF2-HMAC-SHA-256 and AES-256-GCM in plain Kotlin, for the systems whose own library cannot be called from here at once (iPhone, iPad and
 * the browser engine of Ubuntu Touch). SharedTest compares every function with the JVM's own on random input. It protects a file at rest on
 * the person's own device; it makes no claim about timing attacks.
 */
object SoftCrypto {
    private val K = IntArray(64); private val H0 = IntArray(8); private val SBOX = IntArray(256); private val TE = IntArray(256)
    init {
        // the round constants are the fractional parts of the cube and square roots of the first primes
        val primes = ArrayList<Int>(); var n = 2; while (primes.size < 64) { if (primes.none { n % it == 0 }) primes += n; n++ }
        fun root32(p: Int, cube: Boolean): Int { // integer root of p * 2^(32k), so no floating point is involved
            var lo = 0L; var hi = 1L shl 36; fun big(x: Long): Boolean { // x^k <= p << 32k ?
                val a = x ushr 32; val b = x and 0xffffffffL                                     // x = a*2^32 + b
                // compare with arbitrary precision on 32-bit limbs
                fun mul(u: LongArray, v: LongArray): LongArray { val r = LongArray(u.size + v.size); for (i in u.indices) { var c = 0L; for (j in v.indices) { val t = u[i].toULong() * v[j].toULong() + r[i + j].toULong() + c.toULong(); r[i + j] = (t and 0xffffffffuL).toLong(); c = (t shr 32).toLong() }; r[i + v.size] += c }; return r }
                val xs = longArrayOf(b, a); var pw = mul(xs, xs); if (cube) pw = mul(pw, xs)
                val t = LongArray(pw.size); t[if (cube) 3 else 2] = p.toLong()
                for (i in pw.indices.reversed()) if (pw[i] != t[i]) return pw[i] < t[i]
                return true }
            while (hi - lo > 1) { val m = (lo + hi) / 2; if (big(m)) lo = m else hi = m }
            return lo.toInt() }
        for (i in 0 until 64) K[i] = root32(primes[i], true); for (i in 0 until 8) H0[i] = root32(primes[i], false)
        // AES S-box from its definition: inverse in GF(2^8), then the affine step
        var p = 1; var q = 1
        do { p = p xor ((p shl 1) and 0xff) xor (if (p and 0x80 != 0) 0x1b else 0); q = q xor (q shl 1); q = q xor (q shl 2); q = q xor (q shl 4); q = q and 0xff; if (q and 0x80 != 0) q = q xor 0x09
            fun rl(x: Int, k: Int) = ((x shl k) or (x ushr (8 - k))) and 0xff
            SBOX[p] = q xor rl(q, 1) xor rl(q, 2) xor rl(q, 3) xor rl(q, 4) xor 0x63 } while (p != 1)
        SBOX[0] = 0x63
        for (i in 0 until 256) { val s = SBOX[i]; val s2 = ((s shl 1) xor (if (s and 0x80 != 0) 0x1b else 0)) and 0xff; TE[i] = (s2 shl 24) or (s shl 16) or (s shl 8) or (s2 xor s) }
    }

    private fun compress(h: IntArray, w: IntArray) {
        for (i in 16 until 64) { val a = w[i - 15]; val b = w[i - 2]; w[i] = w[i - 16] + (a.rotateRight(7) xor a.rotateRight(18) xor (a ushr 3)) + w[i - 7] + (b.rotateRight(17) xor b.rotateRight(19) xor (b ushr 10)) }
        var a = h[0]; var b = h[1]; var c = h[2]; var d = h[3]; var e = h[4]; var f = h[5]; var g = h[6]; var k = h[7]
        for (i in 0 until 64) { val t1 = k + (e.rotateRight(6) xor e.rotateRight(11) xor e.rotateRight(25)) + ((e and f) xor (e.inv() and g)) + K[i] + w[i]
            val t2 = (a.rotateRight(2) xor a.rotateRight(13) xor a.rotateRight(22)) + ((a and b) xor (a and c) xor (b and c)); k = g; g = f; f = e; e = d + t1; d = c; c = b; b = a; a = t1 + t2 }
        h[0] += a; h[1] += b; h[2] += c; h[3] += d; h[4] += e; h[5] += f; h[6] += g; h[7] += k
    }
    private fun word(b: ByteArray, i: Int) = ((b[i].toInt() and 255) shl 24) or ((b[i + 1].toInt() and 255) shl 16) or ((b[i + 2].toInt() and 255) shl 8) or (b[i + 3].toInt() and 255)
    /** SHA-256 going on from state [h], which has already taken [before] bytes. */
    private fun finish(h: IntArray, before: Int, m: ByteArray): IntArray { val total = before + m.size; val pad = ByteArray(((m.size + 9 + 63) / 64) * 64); m.copyInto(pad); pad[m.size] = 0x80.toByte()
        val bits = total.toLong() * 8; for (i in 0 until 8) pad[pad.size - 1 - i] = (bits ushr (8 * i)).toByte()
        val w = IntArray(64); for (o in pad.indices step 64) { for (i in 0 until 16) w[i] = word(pad, o + 4 * i); compress(h, w) }; return h }
    private fun bytes(h: IntArray) = ByteArray(h.size * 4) { (h[it / 4] ushr (24 - 8 * (it % 4))).toByte() }
    fun sha256(m: ByteArray): ByteArray = bytes(finish(H0.copyOf(), 0, m))

    fun pbkdf2(password: ByteArray, salt: ByteArray, rounds: Int): ByteArray {
        val key = (if (password.size > 64) sha256(password) else password).copyOf(64); val w = IntArray(64)
        fun start(x: Int): IntArray { val b = ByteArray(64) { (key[it].toInt() xor x).toByte() }; for (i in 0 until 16) w[i] = word(b, 4 * i); return H0.copyOf().also { compress(it, w) } }
        val inner = start(0x36); val outer = start(0x5c)
        var u = finish(outer.copyOf(), 64, bytes(finish(inner.copyOf(), 64, salt + byteArrayOf(0, 0, 0, 1)))); val out = u.copyOf()
        fun tail() { w[8] = 0x80000000.toInt(); for (i in 9 until 15) w[i] = 0; w[15] = (64 + 32) * 8 }
        val h = IntArray(8)
        for (r in 1 until rounds) { u.copyInto(w); tail(); inner.copyInto(h); compress(h, w); h.copyInto(w); tail(); val o = outer.copyOf(); compress(o, w); u = o; for (i in 0 until 8) out[i] = out[i] xor u[i] }
        return bytes(out)
    }

    private fun sub(x: Int) = (SBOX[x ushr 24] shl 24) or (SBOX[(x ushr 16) and 255] shl 16) or (SBOX[(x ushr 8) and 255] shl 8) or SBOX[x and 255]
    private fun expand(key: ByteArray): IntArray { val w = IntArray(60); for (i in 0 until 8) w[i] = word(key, 4 * i); var rc = 1
        for (i in 8 until 60) { var t = w[i - 1]; if (i % 8 == 0) { t = sub(t.rotateLeft(8)) xor (rc shl 24); rc = rc shl 1 } else if (i % 8 == 4) t = sub(t); w[i] = w[i - 8] xor t }; return w }
    private fun encrypt(k: IntArray, b: IntArray, out: IntArray) {
        var s0 = b[0] xor k[0]; var s1 = b[1] xor k[1]; var s2 = b[2] xor k[2]; var s3 = b[3] xor k[3]
        fun t(a: Int, b: Int, c: Int, d: Int) = TE[a ushr 24] xor TE[(b ushr 16) and 255].rotateRight(8) xor TE[(c ushr 8) and 255].rotateRight(16) xor TE[d and 255].rotateRight(24)
        for (r in 1 until 14) { val a = t(s0, s1, s2, s3) xor k[4 * r]; val c = t(s1, s2, s3, s0) xor k[4 * r + 1]; val d = t(s2, s3, s0, s1) xor k[4 * r + 2]; val e = t(s3, s0, s1, s2) xor k[4 * r + 3]; s0 = a; s1 = c; s2 = d; s3 = e }
        fun f(a: Int, b: Int, c: Int, d: Int) = (SBOX[a ushr 24] shl 24) or (SBOX[(b ushr 16) and 255] shl 16) or (SBOX[(c ushr 8) and 255] shl 8) or SBOX[d and 255]
        out[0] = f(s0, s1, s2, s3) xor k[56]; out[1] = f(s1, s2, s3, s0) xor k[57]; out[2] = f(s2, s3, s0, s1) xor k[58]; out[3] = f(s3, s0, s1, s2) xor k[59]
    }
    /** Multiplies [y] by [h] in GF(2^128), bit by bit, as GCM defines it. */
    private fun mul(y: IntArray, h: IntArray) { var z0 = 0; var z1 = 0; var z2 = 0; var z3 = 0; var v0 = h[0]; var v1 = h[1]; var v2 = h[2]; var v3 = h[3]
        for (i in 0 until 4) { val x = y[i]; for (j in 31 downTo 0) { val on = -((x ushr j) and 1); z0 = z0 xor (v0 and on); z1 = z1 xor (v1 and on); z2 = z2 xor (v2 and on); z3 = z3 xor (v3 and on)
            val low = -(v3 and 1); v3 = (v3 ushr 1) or (v2 shl 31); v2 = (v2 ushr 1) or (v1 shl 31); v1 = (v1 ushr 1) or (v0 shl 31); v0 = (v0 ushr 1) xor (low and 0xE1000000.toInt()) } }
        y[0] = z0; y[1] = z1; y[2] = z2; y[3] = z3 }
    private fun ghash(h: IntArray, c: ByteArray, n: Int): IntArray { val y = IntArray(4); val b = ByteArray(16); var o = 0
        while (o < n) { b.fill(0); c.copyInto(b, 0, o, minOf(o + 16, n)); for (i in 0 until 4) y[i] = y[i] xor word(b, 4 * i); mul(y, h); o += 16 }
        val bits = n.toLong() * 8; y[2] = y[2] xor (bits ushr 32).toInt(); y[3] = y[3] xor bits.toInt(); mul(y, h); return y }
    private fun counter(k: IntArray, iv: ByteArray, from: ByteArray, n: Int): ByteArray { val out = ByteArray(n); val c = intArrayOf(word(iv, 0), word(iv, 4), word(iv, 8), 1); val s = IntArray(4); var o = 0
        while (o < n) { c[3]++; encrypt(k, c, s); for (i in 0 until minOf(16, n - o)) out[o + i] = (from[o + i].toInt() xor (s[i / 4] ushr (24 - 8 * (i % 4)))).toByte(); o += 16 }; return out }
    private fun tag(k: IntArray, iv: ByteArray, c: ByteArray, n: Int): ByteArray { val h = IntArray(4); encrypt(k, IntArray(4), h); val y = ghash(h, c, n); val s = IntArray(4); encrypt(k, intArrayOf(word(iv, 0), word(iv, 4), word(iv, 8), 1), s); return bytes(IntArray(4) { y[it] xor s[it] }) }

    fun seal(key: ByteArray, iv: ByteArray, plain: ByteArray): ByteArray { require(key.size == 32 && iv.size == 12); val k = expand(key); val c = counter(k, iv, plain, plain.size); return c + tag(k, iv, c, c.size) }
    fun open(key: ByteArray, iv: ByteArray, sealed: ByteArray): ByteArray? { require(key.size == 32 && iv.size == 12); val n = sealed.size - 16; if (n < 0) return null
        val k = expand(key); val t = tag(k, iv, sealed, n); var bad = 0; for (i in 0 until 16) bad = bad or (t[i].toInt() xor sealed[n + i].toInt()); return if (bad == 0) counter(k, iv, sealed, n) else null }
}
