# Criteria REST API

All paths start with `/api/criteria-sets`. Buyer ownership is enforced in command and query services. Supplier open listing exposes only latest published versions of nonarchived sets. No entity serialization.

- GET /: buyer list; GET /?open=true: supplier open list.
- POST /: create set and initial draft; 201 with id and Location.
- GET /{setId}: summary; GET /{setId}/versions: version summaries; GET /{setId}/versions/{versionId}: details including requirements.
- POST /{setId}/versions: copy latest published to draft; 201.
- POST /{setId}/versions/{versionId}/requirements: add; 201 with id. PUT or DELETE same path plus /{requirementId}: 204.
- POST /{setId}/versions/{versionId}/publish and POST /{setId}/archive: 204.

Request fields: name, description; requirement also ruleType, params, mandatory, weight. Shared problem details map 400/401/403; module advice maps 404/409. No new migrations.

Open listing is supplier-only; buyer list includes archived sets. No organization-name lookup or supplier version detail endpoint in this stage. Demo frontend must use returned version IDs instead of 20.

AI-assisted implementation: source inspection of backend-debug.zip; generated API and tests. Verify locally with Maven and record results in AI log.
