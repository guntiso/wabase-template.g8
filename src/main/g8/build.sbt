import com.typesafe.config.ConfigFactory
import sbtassembly.AssemblyPlugin.autoImport.assembly
import sbtassembly.MergeStrategy
import sbtassembly.PathList

import org.mojoz.MojozPlugin
import org.mojoz.metadata.ViewDef
import org.mojoz.querease.Querease
import org.mojoz.metadata.out.DdlGenerator
import org.wabase.{AppQuerease, DefaultAppMdConventions}
import org.wabase.compiling.WabaseViewCompiler

import sbt.Project.inConfig
import sbt.Defaults.testSettings

import scala.collection.immutable

ThisBuild / scalaVersion := "3.9.0" // 2.13.18
ThisBuild / version      := "0.1.0-SNAPSHOT"

val wabaseVersion      = "8.1.2"
val comSunActivationV  = "2.0.1"
val comSunMailV        = "2.0.2"
// Same flags the sbt shell script sets for itself. Forked run/test JVMs do not
// inherit those, and Scala 3 on JDK 25 hits both without them.
val forkedJavaOptions = Seq(
  "--enable-native-access=ALL-UNNAMED",
  "--sun-misc-unsafe-memory-access=allow",
)

javacOptions ++= Seq("-source", "25", "-target", "25", "-Xlint")
initialize := {
  val _ = initialize.value
  val javaVersion = sys.props("java.specification.version")
  if (javaVersion != "25")
    sys.error("Java 25 is required for this project. Found " + javaVersion + " instead")
}

lazy val dependencies = Seq(
  "org.wabase"                  %% "wabase"                 % wabaseVersion,
  "org.bouncycastle"            %  "bcprov-jdk18on"         % "1.85.2",
  "org.bouncycastle"            %  "bcpkix-jdk18on"         % "1.85",
  "com.github.jwt-scala"        %% "jwt-core"               % "11.0.4",
  "com.github.jwt-scala"        %% "jwt-json-common"        % "11.0.4",
  "io.github.samueleresca"      %% "pekko-quartz-scheduler" % "1.3.0-pekko-1.1.x",
  "org.hsqldb"                  %  "hsqldb"                 % "2.7.4",

  ("io.swagger.core.v3"         %  "swagger-jaxrs2-jakarta" % "2.2.54")
    .exclude("jakarta.activation" % "jakarta.activation-api"),

  "org.xhtmlrenderer"           %  "flying-saucer-pdf"      % "10.5.0",

  // Keep simple-java-mail: exclude other mail/activation
  ("org.simplejavamail"         %  "simple-java-mail"       % "9.3.2")
    .exclude("org.eclipse.angus"  % "angus-mail")
    .exclude("org.eclipse.angus"  % "angus-activation")
    .exclude("jakarta.mail"       % "jakarta.mail-api")
    .exclude("jakarta.activation" % "jakarta.activation-api")
    .exclude("com.sun.activation" % "jakarta.activation"),

  // for custom data validations
  "org.graalvm.js"              %  "js"                     % "25.3.4.1",
  "org.graalvm.js"              %  "js-scriptengine"        % "25.3.4.1",

  // activation + mail implementation --> keep (com.sun.*)
  "com.sun.activation"          %  "jakarta.activation"     % comSunActivationV,
  "com.sun.mail"                %  "jakarta.mail"           % comSunMailV
)

lazy val testsDependencies = Seq(
  "org.scalatest" %% "scalatest" % "3.2.20" % Test
)

lazy val integrationTestDependencies = Seq(
  ("org.wabase" %% "wabase" % wabaseVersion % Test).classifier("tests")
)

lazy val commonSettings = Seq(
  scalacOptions := Seq(
    "-unchecked",
    "-deprecation",
    "-feature",
    "-encoding", "utf8"
  ),
  fork := true,
  Compile / javaOptions ++= forkedJavaOptions,
  Test / javaOptions ++= forkedJavaOptions,
  Test / testOptions += Tests.Argument(TestFrameworks.ScalaTest, "-oDS")
)

lazy val mojozSettings = Seq(
  mojozDbNaming := identity,
  mojozDtosPackage := "dto",
  mojozDtosImports := Seq(
    "org.tresql._",
    "org.wabase.{ Dto, DtoWithId }"
  ),
  mojozShouldCompileViews := true,
  mojozShouldGenerateDtoImplied := false, // use dto field in views to override
  mojozMdConventions := Def.uncached(
    new DefaultAppMdConventions(org.mojoz.MojozTableMetadataPlugin.mojozResourceLoader((Compile / resourceDirectories).value))()
  ),
  mojozQuerease := Def.uncached {
    val _ = (MojozMacroCompile / mojozMacroCompile).value
    new AppQuerease with WabaseViewCompiler {
      override lazy val aliasToDb             = mojozDbAliasToDb.value
      override lazy val yamlMetadata          = mojozRawYamlMetadata.value
      override lazy val typeDefs              = mojozTypeDefs.value
      override lazy val tableMetadata         = mojozTableMetadata.value
      override lazy val resourceClassLoader   = MojozPlugin.getMojozResourceClassLoader(mojozResourceClassLoaderFiles.value)
      override lazy val uninheritableExtras   = mojozUninheritableExtras.value
      override lazy val checkInvocations      = false
      override protected lazy val parserCacheSize = -1 // unlimited cache for compilation
    }
  },
//  mojozShowFailedViewQuery := true,
)

lazy val assemblySettings = Seq(
  assembly / assemblyMergeStrategy := {
    case PathList("META-INF", "versions", rest @ _*) if rest.lastOption.contains("module-info.class") =>
      MergeStrategy.discard

    case PathList("META-INF", "versions", "9", "OSGI-INF", "MANIFEST.MF") =>
      MergeStrategy.discard

    case PathList("META-INF", "versions", "11", "OSGI-INF", "MANIFEST.MF") =>
      MergeStrategy.discard  // Discard duplicates; keep the first occurrence

    case "module-info.class" | "application.conf" | "LICENSE-2.0.txt" =>
      MergeStrategy.discard

    case "reference.conf" =>
      CustomMergeStrategy("reverse-concat-of-reference-conf") { conflicts =>
        MergeStrategy.concat(conflicts.reverse)
      }

    case PathList("jakarta", "mail", _ @ _*) =>
      MergeStrategy.first
    case PathList("jakarta", "activation", _ @ _*) =>
      MergeStrategy.first

    case x if x.endsWith("logback-test.xml")          => MergeStrategy.discard
    case x if x.endsWith("logback-test.example.xml")  => MergeStrategy.discard

    case x =>
      val oldStrategy = (assembly / assemblyMergeStrategy).value
      oldStrategy(x)
  }
)

lazy val root = (project in file("."))
  .enablePlugins(MojozPlugin, MojozGenerateSchemaPlugin)
  .configs(MojozMacroCompile)
  .settings(
    name := "$name$",
    libraryDependencies ++= dependencies ++ testsDependencies,

    // dependency overrides: force the single com.sun.* activation + mail impl
    dependencyOverrides ++= Seq(
      "com.sun.activation" % "jakarta.activation" % comSunActivationV,
      "com.sun.mail"       % "jakarta.mail"       % comSunMailV
    ),

    resolvers ++= Seq(
      "snapshots" at "https://central.sonatype.com/repository/maven-snapshots",
      "Typesafe Simple Repository" at "https://repo.typesafe.com/typesafe/simple/maven-releases",
      "MavenRepository" at "https://mvnrepository.com"
    ),

    commonSettings,
    mojozSettings,
    assemblySettings,

    mojozSchemaSqlFiles := Def.uncached(Seq(
      (LocalRootProject / baseDirectory).value / "db" / "db-schema.sql"
    )),
    mojozSchemaSqlGenerators := Def.uncached(Seq(
      DdlGenerator.postgresql(typeDefs = mojozTypeDefs.value)
    )),
    Compile / compileIncremental := Def.uncached {
      val webFolder = baseDirectory.value / "web"
      val classDir    = (Compile / classDirectory).value
      Path.selectSubpaths(webFolder, _.isFile).foreach { case (f, p) =>
        val dest = classDir / webFolder.getName / p.replace(java.io.File.separatorChar, '/')
        IO.createDirectory(dest.getParentFile)
        IO.copyFile(f, dest, preserveLastModified = true)
      }
      (Compile / copyResources).value
      (Compile / compileIncremental).value
    }, // copy web and other resources
    Compile / mainClass := Some("org.wabase.WabaseServer")
  )

lazy val it = (project in file("src/it"))
  .dependsOn(root % "test->test;compile->compile")
  .settings(commonSettings*)
  .settings(
    publish / skip := true,
    libraryDependencies ++= (integrationTestDependencies ++ testsDependencies),
    Test / javaOptions ++= Seq("-Xmx2G"),
    Test / parallelExecution := false,
    Test / resourceDirectory := baseDirectory.value / "resources",
    Test / scalaSource := baseDirectory.value / "scala",
    // Test / testOptions += Tests.Argument(TestFrameworks.ScalaTest, "-h", name.value + "-it-report"),
    Test / fork := true,
    Test / testOptions += Tests.Argument(TestFrameworks.ScalaTest, "-oDS")
  )
