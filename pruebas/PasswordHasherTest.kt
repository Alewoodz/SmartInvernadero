package cl.invernadero.smart

fun main() {
    val password = "PruebaLocal123".toCharArray()
    val wrong = "OtraClave123".toCharArray()
    val first = PasswordHasher.salt()
    val second = PasswordHasher.salt()
    check(!first.contentEquals(second))
    for (algorithm in listOf(PasswordHasher.MODERN, PasswordHasher.LEGACY)) {
        val hash = PasswordHasher.derive(password, first, algorithm)
        check(hash.size == 32)
        check(PasswordHasher.matches(password, first, algorithm, hash))
        check(!PasswordHasher.matches(wrong, first, algorithm, hash))
        check(!PasswordHasher.matches(password, second, algorithm, hash))
        hash.fill(0)
    }
    password.fill('\u0000'); wrong.fill('\u0000')
    println("OK: derivación, contraseña válida, contraseña incorrecta y sal distinta.")
}
