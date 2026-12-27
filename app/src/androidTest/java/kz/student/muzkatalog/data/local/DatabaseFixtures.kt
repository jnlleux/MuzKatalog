package kz.student.muzkatalog.data.local

import kz.student.muzkatalog.data.local.entity.UserEntity

/** Тек Android instrumentation тесттеріне арналған аккаунт fixture-і. */
internal fun testUser(email: String, name: String = "Test user") = UserEntity(
    name = name,
    email = email,
    passwordHash = "test-only-hash",
    salt = "test-only-salt",
    createdAt = 1L
)
