
# gambling-variations-frontend

This is the new gambling-variations-frontend repository

## Formatting and licence headers

The Scala sources in `app`, `test` and `it` are formatted with scalafmt, and every file starts with the
HMRC licence header. A local build formats the files and adds any missing header every time it compiles.
A CI build checks them instead and fails when a file is not formatted or has no header, so commit the
files as the local build left them.

To format everything and add the missing headers without compiling:

```
sbt scalafmtAll it/scalafmtAll scalafmtSbt headerCreateAll it/headerCreateAll
```

### Checking before a push

A git pre-push hook can run the same checks as CI, so that a push of unformatted code or of a file
without a licence header is stopped before it reaches the PR build. Git does not install hooks from the
repository, so each clone needs it once. To install it, run this in the root of the clone:

```
cat > .git/hooks/pre-push <<'EOF'
#!/bin/sh
sbt -Dsbt.supershell=false scalafmtCheckAll it/scalafmtCheckAll scalafmtSbtCheck headerCheckAll it/headerCheckAll
EOF
chmod +x .git/hooks/pre-push
```

When a check fails, run the `scalafmtAll` command above to format the files and add the headers, commit
the result and push again. To push once without the checks, use `git push --no-verify`. To remove the
hook, delete `.git/hooks/pre-push`.

## Running the service

Service Manager: `sm2 --start DASS_GAMBLING_ALL`

To run all tests and coverage: `./run_all_tests.sh`

To start the server locally: `sbt run`

To check coverage: `sbt clean coverage test it/test coverageReport`

To enable test-only routes when running locally, start the server with: `sbt 'run -Dplay.http.router=testOnlyDoNotUseInAppConf.Routes 10402'`

## Testing agent access locally

Agents are checked against their client list (`hasClient`) on every page.

Stubbed: by default the gambling backend uses `gambling-external-stub` (port 10405), so agent checks pass for any client. Sign in through auth-login-stub as an `Agent` with an `HMRC-MGD-AGNT` enrolment, redirecting to the landing URL `http://localhost:10402/gambling-variations/{regNumber}/change-registration-details`.

Real (local Oracle) agent checks:

1. Point the gambling backend at the local `rds-datacache-proxy` on port **6992**
2. Pick a client MGD reg number that exists in `MGD_DATA.MGD_OPERATOR_DETAILS`
3. Seed the delegated `HMRC-MGD-ORG` enrolment for the agent's credential in `enrolment-store-stub`
4. Sign in through auth-login-stub as an `Agent` with the same CredID and an `HMRC-MGD-AGNT` enrolment, redirecting to the landing URL above

For the full steps, sample requests and troubleshooting, see the `Agent Auth — Local Testing (Gambling / MGD & GTR)` page in Confluence.

## Adding New Pages

### Folder Structure
The project uses domain-based organisation. Each new page should be placed in the appropriate domain folder:

```
app/
├── controllers/[domain]/          # e.g., monthlyreturns/
├── models/[domain]/               # e.g., monthlyreturns/
├── views/[domain]/                # e.g., monthlyreturns/
├── forms/[domain]/                # e.g., monthlyreturns/
├── pages/[domain]/                # e.g., monthlyreturns/
└── viewmodels/checkAnswers/[domain]/
```

```
test/
├── controllers/[domain]/
├── models/[domain]/
├── forms/[domain]/
└── views/[domain]/
```

### Example: routes and messages

```routes
GET        /there-is-a-problem-with-the-service                       controllers.SystemErrorController.onPageLoad()
```

Message key (messages.en):

### Internationalization (i18n)

```properties
systemError.title = Sorry, there is a problem with the service
```
Before adding new translation keys, please check the top of the following files [messages.en](conf/messages.en) | [messages.cy](conf/messages.cy) and review existing entries to avoid duplicates.
Refer to the `DASS Welsh Translation Repository` in confluence. 

### License

This code is open source software licensed under the [Apache 2.0 License]("http://www.apache.org/licenses/LICENSE-2.0.html").