import play.sbt.routes.RoutesKeys
import sbt.Def
import scoverage.ScoverageKeys
import uk.gov.hmrc.versioning.SbtGitVersioning.autoImport.majorVersion

lazy val appName: String = "gambling-variations-frontend"

ThisBuild / majorVersion := 0
ThisBuild / scalaVersion := "3.3.5"

lazy val microservice = (project in file("."))
  .enablePlugins(PlayScala, SbtDistributablesPlugin)
  .disablePlugins(JUnitXmlReportPlugin) // Required to prevent https://github.com/scalatest/scalatest/issues/1427
  .settings(inConfig(Test)(testSettings): _*)
  .settings(scalafmtSettings)
  .settings(headerCheckSettings)
  .settings(ThisBuild / useSuperShell := false)
  .settings(
    name := appName,
    RoutesKeys.routesImport ++= Seq(
      "models.{Mode, NormalMode, CheckMode, BusinessType}",
      "uk.gov.hmrc.play.bootstrap.binders.RedirectUrl"
    ),
    TwirlKeys.templateImports ++= Seq(
      "play.twirl.api.HtmlFormat",
      "play.twirl.api.HtmlFormat._",
      "uk.gov.hmrc.govukfrontend.views.html.components._",
      "uk.gov.hmrc.hmrcfrontend.views.html.components._",
      "uk.gov.hmrc.hmrcfrontend.views.html.helpers._",
      "uk.gov.hmrc.hmrcfrontend.views.config._",
      "views.ViewUtils._",
      "models.Mode",
      "controllers.routes._",
      "viewmodels.govuk.all._"
    ),
    PlayKeys.playDefaultPort := 10402,
    ScoverageKeys.coverageExcludedFiles := "<empty>;Reverse.*;.*handlers.*;.*components.*;" +
      ".*Routes.*;.*viewmodels.govuk.*;",
    ScoverageKeys.coverageMinimumStmtTotal := 80,
    ScoverageKeys.coverageFailOnMinimum := true,
    ScoverageKeys.coverageHighlighting := true,
    scalacOptions ++= Seq(
      "-feature",
      "-deprecation",
      "-Wconf:src=html/.*:s",
      "-Wconf:src=routes/.*:s",
      "-Wconf:msg=Flag.*repeatedly:s"
    ),
    libraryDependencies ++= AppDependencies(),
    retrieveManaged := true,
    pipelineStages := Seq(digest),
    Assets / pipelineStages := Seq(concat)
  )

// Locally the sources are formatted on compile. In a CI build they are checked instead, so that
// unformatted code fails the build rather than being formatted in a workspace that is thrown away.
// sbt sets insideCI when the environment has BUILD_NUMBER (set by Jenkins) or CI.
lazy val scalafmtSettings: Seq[Def.Setting[?]] = Seq(
  Compile / scalafmtOnCompile := !insideCI.value,
  Test / scalafmtOnCompile := !insideCI.value,
  Compile / compile := Def.taskIf {
    if (insideCI.value) (Compile / compile).dependsOn(Compile / scalafmtCheck).value
    else (Compile / compile).value
  }.value,
  Test / compile := Def.taskIf {
    if (insideCI.value) (Test / compile).dependsOn(Test / scalafmtCheck).value
    else (Test / compile).value
  }.value
)

// sbt-auto-build makes compile depend on headerCreate, which adds the licence header to any source
// file that lacks it. In a CI build that would happen in a workspace that is thrown away, and the
// file would merge without a header. In CI headerCreate therefore runs headerCheck instead, which
// fails the build when a file has no header. It replaces headerCreate rather than running beside it,
// since two tasks that compile depends on run in no fixed order.
lazy val headerCheckSettings: Seq[Def.Setting[?]] = Seq(
  Compile / headerCreate := Def.taskIf {
    if (insideCI.value) (Compile / headerCheck).value
    else (Compile / headerCreate).value
  }.value,
  Test / headerCreate := Def.taskIf {
    if (insideCI.value) (Test / headerCheck).value
    else (Test / headerCreate).value
  }.value
)

lazy val testSettings: Seq[Def.Setting[?]] = Seq(
  fork := true,
  unmanagedSourceDirectories += baseDirectory.value / "test-utils",
  testOptions += Tests.Argument(TestFrameworks.ScalaTest, "-S", "12345")
)

lazy val it =
  (project in file("it"))
    .enablePlugins(PlayScala)
    .settings(scalafmtSettings)
    .settings(headerCheckSettings)
    .dependsOn(microservice % "test->test")
