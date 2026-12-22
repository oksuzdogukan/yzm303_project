/**
 * Development-only stand-ins, loaded only with the Spring profile "dev"
 * ({@code SPRING_PROFILES_ACTIVE=dev}).
 *
 * <p>Every module is real now. The dev profile only replaces login (a request header instead of
 * a JWT) and loads demo companies, documents and recipients that are not in the database, so the
 * whole flow can be shown without registering. {@link com.localready.dev.DevCriteriaSeed} creates
 * the demo criteria set through the real criteria module.
 * Never enable this profile in a real deployment:
 * {@link com.localready.dev.DevHeaderCurrentUserProvider} trusts a request header for login.
 * It is kept for the demo; nothing outside this package depends on it.
 */
package com.localready.dev;
