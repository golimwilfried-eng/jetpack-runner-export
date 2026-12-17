#!/system/bin/sh
# Gradle wrapper script (minimal, standard)
DIRNAME=$(dirname "$0")
APP_HOME=$(cd "$DIRNAME" && pwd)
APP_NAME="Gradle"
APP_BASE_NAME=$(basename "$0")

DEFAULT_JVM_OPTS='"-Xmx64m" "-Xms64m"'

if [ -n "$JAVA_HOME" ] ; then
    JAVACMD="$JAVA_HOME/bin/java"
else
    JAVACMD="java"
fi

if [ ! -x "$JAVACMD" ] ; then
    echo "Erreur : JAVA_HOME n'est pas défini ou la commande java est introuvable." >&2
    exit 1
fi

exec "$JAVACMD" \
    $DEFAULT_JVM_OPTS \
    -jar "$APP_HOME/gradle/wrapper/gradle-wrapper.jar" \
    "$@"
