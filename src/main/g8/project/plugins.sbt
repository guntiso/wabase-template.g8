resolvers ++= Seq(
  "snapshots" at "https://central.sonatype.com/repository/maven-snapshots",
)

libraryDependencies ++= Seq(
  "org.wabase" %% "wabase" % "8.1.4",
)

addSbtPlugin("org.mojoz"          % "sbt-mojoz"     % "9.1.2")
addSbtPlugin("com.eed3si9n"       % "sbt-assembly"  % "2.5.0")
addSbtPlugin("nl.gn0s1s"          % "sbt-dotenv"    % "3.4.0")
addSbtPlugin("com.indoorvivants"  % "sbt-revolver"  % "0.11.2")
