package testsupport

/** A null-check for tests: a null fails the test with a clear message. */
fun <T : Any> T?.orFail(): T = this ?: throw AssertionError("expected a value, got null")
