resolvers ++= Seq(
  "snapshots" at "https://central.sonatype.com/repository/maven-snapshots",
)

libraryDependencies ++= Seq(
  "org.wabase" %% "wabase" % "9.0.0-SNAPSHOT",
)

addSbtPlugin("org.mojoz"          % "sbt-mojoz"     % "10.0.0")
addSbtPlugin("com.eed3si9n"       % "sbt-assembly"  % "2.5.0")
addSbtPlugin("nl.gn0s1s"          % "sbt-dotenv"    % "3.4.0")
addSbtPlugin("com.indoorvivants"  % "sbt-revolver"  % "0.11.2")
