/**
 * Development-only stand-ins, loaded only with the Spring profile "dev"
 * ({@code SPRING_PROFILES_ACTIVE=dev}).
 *
 * <p>They let the frontend be tried end to end before the auth, organization, document and
 * decision-policy modules are merged. Criteria and the rule engine are already real;
 * {@link com.localready.dev.DevCriteriaSeed} only creates the demo criteria set through them.
 * Never enable this profile in a real deployment:
 * {@link com.localready.dev.DevHeaderCurrentUserProvider} trusts a request header for login.
 * When all modules are merged, delete this package.
 */
package com.localready.dev;
