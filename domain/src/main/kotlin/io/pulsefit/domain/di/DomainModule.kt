package io.pulsefit.domain.di

/**
 * The domain module is plain Kotlin/JVM: use cases simply carry `@Inject`
 * constructors and are wired by Hilt in the module that consumes them. No provider
 * module is required today; keeping the package documented prevents the classic
 * "where do these bindings live?" question when the domain grows.
 */
internal object DomainWiring
