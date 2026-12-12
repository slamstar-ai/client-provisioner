package com.lux.provisioner;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Builds new-client.sh. The app never runs it: it is downloaded, reviewed, then run manually. */
public final class ScriptBuilder {
    private ScriptBuilder() {}

    /** Database user for this client, e.g. snell -> snell_app. */
    public static String appUser(Map<String, String> p) {
        return PropertiesBuilder.slug(p) + "_app";
    }

    private static final String TEMPLATE = """
#!/bin/bash
# New client setup: @@NAME@@  (@@DATE@@)
# REVIEW BEFORE RUNNING. Adjust the variables at the top.
set -euo pipefail

TEMPLATE_DIR=/home/ramon/snell
TEMPLATE_DB=luxplatform_template_candidate
DB_HOST=wonder2
DB_USER=provisioner
JBOSS=/opt/eap8/jboss-eap-8.1
export PGPASSFILE="${PGPASSFILE:-/opt/scripts/.pgpass}"
LEAK_PATTERN='snell|jennifer|555-0100|snell[.]com|SnellDS|snelldb|/snell'
SECRETS_DIR="$HOME/.client-secrets"

NEW_DIR=@@NEW_DIR@@
NEW_DB=@@NEW_DB@@
APP_USER=@@APP_USER@@
DS_NAME=@@DS_NAME@@
VIDEO_STORAGE_ROOT=@@VIDEO_STORAGE_ROOT@@
VIDEO_NFS_SERVER=@@VIDEO_NFS_SERVER@@
VIDEO_NFS_EXPORT=@@VIDEO_NFS_EXPORT@@
VIDEO_NFS_CLIENT_ADDRESS=@@VIDEO_NFS_CLIENT_ADDRESS@@
VIDEO_NFS_EXPECTED_SOURCE="$VIDEO_NFS_SERVER:$VIDEO_NFS_EXPORT"
DS_SHORT=@@SLUG@@DS
SLUG=@@SLUG@@
APP_NAME=@@SLUG@@
CONTEXT_ROOT=@@CONTEXT_ROOT@@
PASS_FILE="$SECRETS_DIR/$APP_USER.pass"
CLI_FILE="$SECRETS_DIR/$APP_USER.cli"

if [ -z "${EAP_ADMIN_USER:-}" ] ||
   [ -z "${EAP_ADMIN_PASSWORD:-}" ]; then
  echo
  echo "ERROR: Noninteractive JBoss management credentials are required."
  echo "Set EAP_ADMIN_USER and EAP_ADMIN_PASSWORD before running this script."
  echo
  echo "[STOP] JBOSS MANAGEMENT CREDENTIALS MISSING"
  exit 1
fi

jboss_cli() {
  "$JBOSS/bin/jboss-cli.sh" \
    --connect \
    "--user=$EAP_ADMIN_USER" \
    "--password=$EAP_ADMIN_PASSWORD" \
    "$@"
}

DEPLOY_DIR="$JBOSS/standalone/deployments"
REQUESTED_WAR="$DEPLOY_DIR/$APP_NAME.war"

echo "Checking JBoss deployment and context availability"

if [ -e "$REQUESTED_WAR" ] ||
   [ -e "$REQUESTED_WAR.deployed" ] ||
   [ -e "$REQUESTED_WAR.failed" ] ||
   [ -e "$REQUESTED_WAR.dodeploy" ]; then

  echo
  echo "ERROR: JBoss deployment name already exists."
  echo "Deployment: $APP_NAME.war"
  echo
  echo "[STOP] DEPLOYMENT NAME COLLISION"
  exit 1
fi

CONTEXT_OWNER=

for EXISTING_WAR in "$DEPLOY_DIR"/*.war; do
  [ -f "$EXISTING_WAR" ] || continue

  EXISTING_NAME=$(basename "$EXISTING_WAR")
  EXISTING_CONTEXT=$(
    {
      unzip -p "$EXISTING_WAR" WEB-INF/jboss-web.xml 2>/dev/null ||
      true
    } |
    {
      grep -o '<context-root>[^<]*</context-root>' ||
      true
    } |
    head -1
  )

  if [ -n "$EXISTING_CONTEXT" ]; then
    EXISTING_CONTEXT=${EXISTING_CONTEXT#<context-root>}
    EXISTING_CONTEXT=${EXISTING_CONTEXT%</context-root>}
  fi

  if [ -z "$EXISTING_CONTEXT" ]; then
    EXISTING_CONTEXT="/${EXISTING_NAME%.war}"
  fi

  if [ "$EXISTING_CONTEXT" = "$CONTEXT_ROOT" ]; then
    CONTEXT_OWNER="$EXISTING_NAME"
    break
  fi
done

if [ -n "$CONTEXT_OWNER" ]; then
  echo
  echo "ERROR: Requested JBoss context root is already in use."
  echo "Context root: $CONTEXT_ROOT"
  echo "Current owner: $CONTEXT_OWNER"
  echo
  echo "[STOP] CONTEXT ROOT COLLISION"
  exit 1
fi

echo "    Deployment name available: $APP_NAME.war"
echo "    Context root available: $CONTEXT_ROOT"

AGENT_SLUG=@@AGENT_SLUG@@
AGENT_NAME=@@AGENT_NAME@@
AGENT_FIRST_NAME=@@AGENT_FIRST_NAME@@
AGENT_LAST_NAME=@@AGENT_LAST_NAME@@
AGENT_TITLE=@@AGENT_TITLE@@
AGENT_ROLE=@@AGENT_ROLE@@
AGENT_LICENSE=@@AGENT_LICENSE@@
AGENT_BROKERAGE=@@AGENT_BROKERAGE@@
AGENT_BIO=@@AGENT_BIO@@
AGENT_PHOTO=@@AGENT_PHOTO@@
AGENT_PHONE=@@AGENT_PHONE@@
AGENT_EMAIL=@@AGENT_EMAIL@@
AGENT_ADDRESS=@@AGENT_ADDRESS@@
AGENT_WEBSITE=@@AGENT_WEBSITE@@
AGENT_SERVICE_AREAS=@@AGENT_SERVICE_AREAS@@
AGENT_REGIONS=@@AGENT_REGIONS@@
AGENT_INSTAGRAM=@@AGENT_INSTAGRAM@@
AGENT_FACEBOOK=@@AGENT_FACEBOOK@@
AGENT_LINKEDIN=@@AGENT_LINKEDIN@@
AGENT_YOUTUBE=@@AGENT_YOUTUBE@@
AGENT_ZILLOW=@@AGENT_ZILLOW@@
AGENT_REALTOR_COM=@@AGENT_REALTOR_COM@@
FEATURE_AGENT_HOMEPAGE=@@FEATURE_AGENT_HOMEPAGE@@
FEATURE_SEARCH=@@FEATURE_SEARCH@@
FEATURE_COMMUNITIES=@@FEATURE_COMMUNITIES@@
FEATURE_FEATURED_LISTINGS=@@FEATURE_FEATURED_LISTINGS@@

if [ -e "$NEW_DIR" ]; then echo "$NEW_DIR already exists - stopping"; exit 1; fi
command -v openssl >/dev/null || { echo "openssl is required"; exit 1; }
command -v psql >/dev/null || { echo "psql is required"; exit 1; }
command -v createdb >/dev/null || { echo "createdb is required"; exit 1; }
command -v pg_dump >/dev/null || { echo "pg_dump is required"; exit 1; }

if ! psql -w -h "$DB_HOST" -U "$DB_USER" -d postgres -Atc 'SELECT 1' >/dev/null 2>&1; then
  read -rsp "Password for $DB_USER on $DB_HOST: " PGPASSWORD; echo
  export PGPASSWORD
  psql -w -h "$DB_HOST" -U "$DB_USER" -d postgres -Atc 'SELECT 1' >/dev/null || {
    echo "Could not sign in to the database as $DB_USER"; exit 1;
  }
fi

cleanup_hint() {
  echo
  echo "FAILED. To start over, run:"
  echo "  dropdb -h $DB_HOST -U $DB_USER --if-exists $NEW_DB"
  echo "  psql -h $DB_HOST -U $DB_USER -d postgres -c 'DROP ROLE IF EXISTS $APP_USER'"
  echo "  rm -rf -- $NEW_DIR"
  echo "  rm -f $SECRETS_DIR/$APP_USER.*"
}
trap cleanup_hint ERR

echo "1/6 Copying the project"
mkdir -p "$NEW_DIR"
tar -C "$TEMPLATE_DIR" --exclude=./build --exclude='*.bak*' --exclude='*Harness.java' --exclude=./.git -cf - . | tar -C "$NEW_DIR" -xf -
cp client.properties "$NEW_DIR/web/WEB-INF/client.properties"

# VIDEO_STORAGE_CONTRACT_V1
echo "Validating client-specific video storage..."
EXPECTED_VIDEO_STORAGE_ROOT="/mnt/$SLUG-media/videos"

if [ "$VIDEO_STORAGE_ROOT" != "$EXPECTED_VIDEO_STORAGE_ROOT" ]; then
  echo "STOP: generated video-storage path is inconsistent"
  echo "expected=$EXPECTED_VIDEO_STORAGE_ROOT"
  echo "actual=$VIDEO_STORAGE_ROOT"
  exit 1
fi

if ! grep -Fxq \
  "client.videoStorageRoot=$VIDEO_STORAGE_ROOT" \
  "$NEW_DIR/web/WEB-INF/client.properties"
then
  echo "STOP: generated client.properties video-storage value is missing or inconsistent"
  exit 1
fi

if [ ! -d "$VIDEO_STORAGE_ROOT" ]; then
  echo "STOP: client video-storage directory does not exist"
  echo "Provision or mount this directory before continuing:"
  echo "  $VIDEO_STORAGE_ROOT"
  exit 1
fi

if [ ! -r "$VIDEO_STORAGE_ROOT" ] ||
   [ ! -w "$VIDEO_STORAGE_ROOT" ] ||
   [ ! -x "$VIDEO_STORAGE_ROOT" ]; then
  echo "STOP: client video-storage directory is not readable, writable, and searchable"
  echo "  $VIDEO_STORAGE_ROOT"
  exit 1
fi

VIDEO_FINDMNT_SOURCE="$(
  findmnt -rn \
    --mountpoint "$VIDEO_STORAGE_ROOT" \
    -o SOURCE 2>/dev/null || true
)"

VIDEO_FINDMNT_FSTYPE="$(
  findmnt -rn \
    --mountpoint "$VIDEO_STORAGE_ROOT" \
    -o FSTYPE 2>/dev/null || true
)"

VIDEO_FINDMNT_OPTIONS="$(
  findmnt -rn \
    --mountpoint "$VIDEO_STORAGE_ROOT" \
    -o OPTIONS 2>/dev/null || true
)"

if [ "$VIDEO_FINDMNT_SOURCE" != \
     "$VIDEO_NFS_EXPECTED_SOURCE" ]; then
  echo "STOP: video storage NFS source is inconsistent"
  echo "expected=$VIDEO_NFS_EXPECTED_SOURCE"
  echo "actual=${VIDEO_FINDMNT_SOURCE:-<none>}"
  exit 1
fi

case "$VIDEO_FINDMNT_FSTYPE" in
  nfs|nfs4)
    ;;
  *)
    echo "STOP: video storage filesystem is not NFS"
    echo "fstype=${VIDEO_FINDMNT_FSTYPE:-<none>}"
    exit 1
    ;;
esac

case ",$VIDEO_FINDMNT_OPTIONS," in
  *,vers=4.2,*)
    ;;
  *)
    echo "STOP: video storage is not mounted with NFS 4.2"
    echo "options=${VIDEO_FINDMNT_OPTIONS:-<none>}"
    exit 1
    ;;
esac

if [ ! -r /etc/fstab ]; then
  echo "STOP: /etc/fstab is not readable"
  exit 1
fi

VIDEO_FSTAB_LINE="$(
  awk \
    -v src="$VIDEO_NFS_EXPECTED_SOURCE" \
    -v dst="$VIDEO_STORAGE_ROOT" \
    '$1 == src && $2 == dst { print; exit }' \
    /etc/fstab
)"

if [ -z "$VIDEO_FSTAB_LINE" ]; then
  echo "STOP: persistent NFS video mount is absent"
  echo "source=$VIDEO_NFS_EXPECTED_SOURCE"
  echo "target=$VIDEO_STORAGE_ROOT"
  exit 1
fi

VIDEO_FSTAB_TYPE="$(
  printf '%s\n' "$VIDEO_FSTAB_LINE" |
    awk '{print $3}'
)"

VIDEO_FSTAB_OPTIONS="$(
  printf '%s\n' "$VIDEO_FSTAB_LINE" |
    awk '{print $4}'
)"

case "$VIDEO_FSTAB_TYPE" in
  nfs|nfs4)
    ;;
  *)
    echo "STOP: persistent video mount type is not NFS"
    echo "fstype=${VIDEO_FSTAB_TYPE:-<none>}"
    exit 1
    ;;
esac

case ",$VIDEO_FSTAB_OPTIONS," in
  *,vers=4.2,*)
    ;;
  *)
    echo "STOP: persistent video mount lacks vers=4.2"
    exit 1
    ;;
esac

case ",$VIDEO_FSTAB_OPTIONS," in
  *,_netdev,*)
    ;;
  *)
    echo "STOP: persistent video mount lacks _netdev"
    exit 1
    ;;
esac

case ",$VIDEO_FSTAB_OPTIONS," in
  *,nofail,*)
    ;;
  *)
    echo "STOP: persistent video mount lacks nofail"
    exit 1
    ;;
esac

if ! timeout 5 bash -c \
  "</dev/tcp/$VIDEO_NFS_SERVER/2049" \
  >/dev/null 2>&1
then
  echo "STOP: configured NFS server TCP 2049 is unreachable"
  echo "server=$VIDEO_NFS_SERVER"
  exit 1
fi

echo "PASS: client-specific video storage is complete"
echo "      source=$VIDEO_NFS_EXPECTED_SOURCE"
echo "      target=$VIDEO_STORAGE_ROOT"
echo "      nfs_version=4.2"
echo "      client_address=$VIDEO_NFS_CLIENT_ADDRESS"
# END VIDEO_STORAGE_CONTRACT_V1

# WHITE_LABEL_PRESENTATION_CONTRACT_V1
# Validate the copied application before persistence, database, datasource,
# build, or deployment work. Fragments are excluded because they do not
# contain a complete HTML document.
echo "Validating white-label presentation contract..."

PRESENTATION_PAGES=0
EXACTLY_ONE_CONFIG=0
EXACTLY_ONE_THEME=0
CONFIG_BEFORE_THEME=0
CONTRACT_FAILURES=0

while IFS= read -r -d '' JSP_FILE
do
  if ! grep -Eiq '<!doctype[[:space:]]+html|<html([[:space:]>])|<head([[:space:]>])' "$JSP_FILE"; then
    continue
  fi

  PRESENTATION_PAGES=$((PRESENTATION_PAGES + 1))

  CONFIG_COUNT=$(
    grep -Ec '<%@[[:space:]]+include[[:space:]]+file="/config[.]jsp"[[:space:]]+%>' "$JSP_FILE" ||
    true
  )

  THEME_COUNT=$(
    grep -Ec '<%@[[:space:]]+include[[:space:]]+file="/theme[.]jsp"[[:space:]]+%>' "$JSP_FILE" ||
    true
  )

  if [ "$CONFIG_COUNT" -eq 1 ]; then
    EXACTLY_ONE_CONFIG=$((EXACTLY_ONE_CONFIG + 1))
  else
    echo "FAIL: $JSP_FILE config.jsp count=$CONFIG_COUNT expected=1"
    CONTRACT_FAILURES=$((CONTRACT_FAILURES + 1))
  fi

  if [ "$THEME_COUNT" -eq 1 ]; then
    EXACTLY_ONE_THEME=$((EXACTLY_ONE_THEME + 1))
  else
    echo "FAIL: $JSP_FILE theme.jsp count=$THEME_COUNT expected=1"
    CONTRACT_FAILURES=$((CONTRACT_FAILURES + 1))
  fi

  if [ "$CONFIG_COUNT" -eq 1 ] &&
     [ "$THEME_COUNT" -eq 1 ]; then

    if awk '
      BEGIN {
        seen_config = 0
        seen_theme = 0
        config_pos = 0
        theme_pos = 0
        offset = 0
      }
      {
        if (!seen_config) {
          p = index($0, "/config.jsp")
          if (p > 0) {
            config_pos = offset + p
            seen_config = 1
          }
        }

        if (!seen_theme) {
          p = index($0, "/theme.jsp")
          if (p > 0) {
            theme_pos = offset + p
            seen_theme = 1
          }
        }

        offset += length($0) + 1
      }
      END {
        exit !(seen_config && seen_theme && config_pos < theme_pos)
      }
    ' "$JSP_FILE"
    then
      CONFIG_BEFORE_THEME=$((CONFIG_BEFORE_THEME + 1))
    else
      echo "FAIL: $JSP_FILE config.jsp must precede theme.jsp"
      CONTRACT_FAILURES=$((CONTRACT_FAILURES + 1))
    fi
  fi
done < <(
  find "$NEW_DIR/web" \
    -type f \
    -name '*.jsp' \
    ! -name '*.before-*' \
    ! -name '*.bak-*' \
    ! -name '*.backup-*' \
    ! -name '*.orig' \
    -print0
)

echo "presentation_pages=$PRESENTATION_PAGES"
echo "exactly_one_config=$EXACTLY_ONE_CONFIG"
echo "exactly_one_theme=$EXACTLY_ONE_THEME"
echo "config_before_theme=$CONFIG_BEFORE_THEME"
echo "contract_failures=$CONTRACT_FAILURES"

if [ "$PRESENTATION_PAGES" -ne 32 ]; then
  echo "FAIL: expected 32 complete presentation JSPs"
  CONTRACT_FAILURES=$((CONTRACT_FAILURES + 1))
fi

if [ "$EXACTLY_ONE_CONFIG" -ne 32 ]; then
  echo "FAIL: expected exactly one config.jsp include on all 32 pages"
  CONTRACT_FAILURES=$((CONTRACT_FAILURES + 1))
fi

if [ "$EXACTLY_ONE_THEME" -ne 32 ]; then
  echo "FAIL: expected exactly one theme.jsp include on all 32 pages"
  CONTRACT_FAILURES=$((CONTRACT_FAILURES + 1))
fi

if [ "$CONFIG_BEFORE_THEME" -ne 32 ]; then
  echo "FAIL: expected config.jsp before theme.jsp on all 32 pages"
  CONTRACT_FAILURES=$((CONTRACT_FAILURES + 1))
fi

if [ "$CONTRACT_FAILURES" -ne 0 ]; then
  echo "STOP: white-label presentation contract validation failed"
  exit 1
fi

echo "PASS: white-label presentation contract verified"
# END WHITE_LABEL_PRESENTATION_CONTRACT_V1
sed -i "s/^APP_NAME=.*/APP_NAME='$APP_NAME'/" "$NEW_DIR/build.sh"
JBOSS_WEB="$NEW_DIR/web/WEB-INF/jboss-web.xml"

mkdir -p "$(dirname "$JBOSS_WEB")"

cat > "$JBOSS_WEB" <<EOF
<?xml version="1.0" encoding="UTF-8"?>
<jboss-web xmlns="http://www.jboss.com/xml/ns/javaee">
    <context-root>$CONTEXT_ROOT</context-root>
</jboss-web>
EOF

echo "JBoss context root set to $CONTEXT_ROOT"
(cd "$NEW_DIR" && ./prepare-persistence.sh)
echo "Scanning the copy for template-client details..."
if grep -rniE "$LEAK_PATTERN" "$NEW_DIR/src" "$NEW_DIR/web" --include='*.java' --include='*.jsp' --include='*.xml' --include='*.js' | cut -c1-160 | head -40 | grep .; then
  echo "WARNING: template-client information remains. Review before deployment."
fi

echo "2/6 Creating the database user and database"
mkdir -p "$SECRETS_DIR"; chmod 700 "$SECRETS_DIR"
umask 077
APP_PASS=$(openssl rand -hex 24)
printf '%s\\n' "$APP_PASS" > "$PASS_FILE"
psql -h "$DB_HOST" -U "$DB_USER" -d postgres -v ON_ERROR_STOP=1 -q <<SQL
CREATE ROLE "$APP_USER" LOGIN PASSWORD '$APP_PASS';
GRANT "$APP_USER" TO "$DB_USER";
SQL
createdb -h "$DB_HOST" -U "$DB_USER" -O "$APP_USER" "$NEW_DB"

echo "3/6 Copying the table structure from $TEMPLATE_DB"
echo "    No template data is copied."
pg_dump -h "$DB_HOST" -U "$DB_USER" --schema-only --no-owner --no-privileges "$TEMPLATE_DB" |
  PGOPTIONS="-c role=$APP_USER" psql -h "$DB_HOST" -U "$DB_USER" -d "$NEW_DB" -v ON_ERROR_STOP=1 -q -t -o /dev/null

echo "    Granting application access to agent schema"

PGOPTIONS="-c role=$APP_USER" psql \
  -h "$DB_HOST" \
  -U "$DB_USER" \
  -d "$NEW_DB" \
  -v ON_ERROR_STOP=1 \
  -q <<'SQL'

GRANT USAGE ON SCHEMA agent TO CURRENT_USER;

GRANT SELECT, INSERT, UPDATE, DELETE
ON ALL TABLES IN SCHEMA agent
TO CURRENT_USER;

GRANT USAGE, SELECT
ON ALL SEQUENCES IN SCHEMA agent
TO CURRENT_USER;

SQL

echo "    Setting default agent schema privileges"

PGOPTIONS="-c role=$APP_USER" psql \
  -h "$DB_HOST" \
  -U "$DB_USER" \
  -d "$NEW_DB" \
  -v ON_ERROR_STOP=1 \
  -q <<'SQL'

ALTER DEFAULT PRIVILEGES IN SCHEMA agent
GRANT SELECT, INSERT, UPDATE, DELETE
ON TABLES TO CURRENT_USER;

ALTER DEFAULT PRIVILEGES IN SCHEMA agent
GRANT USAGE, SELECT
ON SEQUENCES TO CURRENT_USER;

SQL

echo "4/6 Initializing the primary agent profile"
PGOPTIONS="-c role=$APP_USER" psql \
  -h "$DB_HOST" -U "$DB_USER" -d "$NEW_DB" -v ON_ERROR_STOP=1 \
  -v agent_slug="$AGENT_SLUG" \
  -v agent_name="$AGENT_NAME" \
  -v agent_first_name="$AGENT_FIRST_NAME" \
  -v agent_last_name="$AGENT_LAST_NAME" \
  -v agent_title="$AGENT_TITLE" \
  -v agent_role="$AGENT_ROLE" \
  -v agent_license="$AGENT_LICENSE" \
  -v agent_brokerage="$AGENT_BROKERAGE" \
  -v agent_bio="$AGENT_BIO" \
  -v agent_photo="$AGENT_PHOTO" \
  -v agent_phone="$AGENT_PHONE" \
  -v agent_email="$AGENT_EMAIL" \
  -v agent_address="$AGENT_ADDRESS" \
  -v agent_website="$AGENT_WEBSITE" \
  -v agent_service_areas="$AGENT_SERVICE_AREAS" \
  -v agent_regions="$AGENT_REGIONS" \
  -v agent_instagram="$AGENT_INSTAGRAM" \
  -v agent_facebook="$AGENT_FACEBOOK" \
  -v agent_linkedin="$AGENT_LINKEDIN" \
  -v agent_youtube="$AGENT_YOUTUBE" \
  -v agent_zillow="$AGENT_ZILLOW" \
  -v agent_realtor_com="$AGENT_REALTOR_COM" \
  -v feature_search="$FEATURE_SEARCH" \
  -v feature_communities="$FEATURE_COMMUNITIES" \
  -v feature_featured_listings="$FEATURE_FEATURED_LISTINGS" \
  -q <<'SQL'
BEGIN;

INSERT INTO agent.profile (
  slug, first_name, last_name, display_name, professional_title,
  brokerage_name, license_number, tagline, short_bio, headshot_url,
  phone, email, office_address1, website_url, primary_market,
  contact_enabled, search_enabled, listings_enabled,
  communities_enabled, primary_agent, display_order, active
) VALUES (
  :'agent_slug', :'agent_first_name', :'agent_last_name',
  NULLIF(:'agent_name', ''), NULLIF(:'agent_title', ''),
  NULLIF(:'agent_brokerage', ''), NULLIF(:'agent_license', ''),
  NULLIF(:'agent_role', ''), NULLIF(:'agent_bio', ''),
  NULLIF(:'agent_photo', ''), NULLIF(:'agent_phone', ''),
  NULLIF(:'agent_email', ''), NULLIF(:'agent_address', ''),
  NULLIF(:'agent_website', ''), NULLIF(:'agent_service_areas', ''),
  TRUE, :'feature_search'::BOOLEAN,
  :'feature_featured_listings'::BOOLEAN,
  :'feature_communities'::BOOLEAN, TRUE, 0, TRUE
);

INSERT INTO agent.service_area (
  agent_id, area_name, area_slug, display_order, active
)
SELECT p.agent_id,
       CASE lower(trim(r.region_code))
         WHEN 'dc' THEN 'Washington, DC'
         WHEN 'md' THEN 'Maryland'
         WHEN 'va' THEN 'Northern Virginia'
         ELSE upper(trim(r.region_code))
       END,
       lower(trim(r.region_code)), r.display_order, TRUE
FROM agent.profile p
CROSS JOIN LATERAL (
  SELECT region_value AS region_code,
         row_number() OVER ()::INTEGER AS display_order
  FROM regexp_split_to_table(NULLIF(:'agent_regions', ''), ',') AS region_value
) r
WHERE p.slug = :'agent_slug'
  AND trim(r.region_code) <> '';

INSERT INTO agent.social_link (
  agent_id, platform, profile_url, display_order, active
)
SELECT p.agent_id, s.platform, s.profile_url, s.display_order, TRUE
FROM agent.profile p
CROSS JOIN (
  VALUES
    ('instagram',  NULLIF(:'agent_instagram', ''),   1),
    ('facebook',   NULLIF(:'agent_facebook', ''),    2),
    ('linkedin',   NULLIF(:'agent_linkedin', ''),    3),
    ('youtube',    NULLIF(:'agent_youtube', ''),     4),
    ('zillow',     NULLIF(:'agent_zillow', ''),      5),
    ('realtorCom', NULLIF(:'agent_realtor_com', ''), 6)
) AS s(platform, profile_url, display_order)
WHERE p.slug = :'agent_slug'
  AND s.profile_url IS NOT NULL;

COMMIT;
SQL

AGENT_COUNT=$(PGOPTIONS="-c role=$APP_USER" psql \
  -h "$DB_HOST" -U "$DB_USER" -d "$NEW_DB" -v ON_ERROR_STOP=1 \
  -v agent_slug="$AGENT_SLUG" -At <<'SQL'
SELECT count(*) FROM agent.profile WHERE slug = :'agent_slug';
SQL
)

if [ "$AGENT_COUNT" -ne 1 ]; then
  echo "Primary agent verification failed. Found $AGENT_COUNT records."
  exit 1
fi

echo "    Primary agent created: $AGENT_NAME"
echo "    Agent URL slug: $AGENT_SLUG"
if [ "$FEATURE_AGENT_HOMEPAGE" != "true" ]; then
  echo "    Agent Homepage feature is currently disabled."
fi

echo "5/6 Checking JBoss datasource availability"

DS_EXPECTED_URL="jdbc:postgresql://$DB_HOST:5432/$NEW_DB"
DS_AUDIT=$(mktemp)
chmod 600 "$DS_AUDIT"

if jboss_cli \
     --command="/subsystem=datasources/data-source=$DS_SHORT:read-resource" \
     >"$DS_AUDIT" 2>&1; then
  DS_READ_RC=0
else
  DS_READ_RC=$?
fi

if grep -q '"outcome" => "success"' "$DS_AUDIT"; then

  DS_JNDI=$(
    jboss_cli \
      --command="/subsystem=datasources/data-source=$DS_SHORT:read-attribute(name=jndi-name)" \
      2>/dev/null |
    sed -n 's/.*"result" => "\\(.*\\)".*/\\1/p' |
    head -1
  )

  DS_URL=$(
    jboss_cli \
      --command="/subsystem=datasources/data-source=$DS_SHORT:read-attribute(name=connection-url)" \
      2>/dev/null |
    sed -n 's/.*"result" => "\\(.*\\)".*/\\1/p' |
    head -1
  )

  DS_DRIVER=$(
    jboss_cli \
      --command="/subsystem=datasources/data-source=$DS_SHORT:read-attribute(name=driver-name)" \
      2>/dev/null |
    sed -n 's/.*"result" => "\\(.*\\)".*/\\1/p' |
    head -1
  )

  DS_USER=$(
    jboss_cli \
      --command="/subsystem=datasources/data-source=$DS_SHORT:read-attribute(name=user-name)" \
      2>/dev/null |
    sed -n 's/.*"result" => "\\(.*\\)".*/\\1/p' |
    head -1
  )

  if [ "$DS_JNDI" = "$DS_NAME" ] &&
     [ "$DS_URL" = "$DS_EXPECTED_URL" ] &&
     [ "$DS_DRIVER" = "postgresql" ] &&
     [ "$DS_USER" = "$APP_USER" ]; then

    DS_STATE=MATCH
    echo "    Existing datasource matches requested client: $DS_SHORT"

  else

    DS_STATE=CONFLICT

    echo
    echo "ERROR: JBoss datasource name already exists with a different configuration."
    echo "Management name: $DS_SHORT"
    echo
    echo "Existing:"
    echo "  JNDI:     $DS_JNDI"
    echo "  Database: $DS_URL"
    echo "  Driver:   $DS_DRIVER"
    echo "  User:     $DS_USER"
    echo
    echo "Requested:"
    echo "  JNDI:     $DS_NAME"
    echo "  Database: $DS_EXPECTED_URL"
    echo "  Driver:   postgresql"
    echo "  User:     $APP_USER"

    rm -f "$DS_AUDIT"

    echo
    echo "[STOP] DATASOURCE COLLISION"
    exit 1
  fi

else

  if grep -q 'WFLYCTL0216' "$DS_AUDIT"; then
    DS_STATE=ABSENT
    echo "    Datasource is available for creation: $DS_SHORT"
  else
    echo
    echo "ERROR: Could not determine JBoss datasource state."
    cat "$DS_AUDIT"
    rm -f "$DS_AUDIT"
    exit 1
  fi

fi

rm -f "$DS_AUDIT"

echo "    Datasource state: $DS_STATE"

if [ "$DS_STATE" = "ABSENT" ]; then
  echo "5/6 Creating the JBoss EAP datasource"

  cat > "$CLI_FILE" <<CLI
data-source add --name=$DS_SHORT --jndi-name=$DS_NAME --driver-name=postgresql --connection-url=$DS_EXPECTED_URL --user-name=$APP_USER --password=$APP_PASS --enabled=true --valid-connection-checker-class-name=org.jboss.jca.adapters.jdbc.extensions.postgres.PostgreSQLValidConnectionChecker --validate-on-match=true --idle-timeout-minutes=5
CLI

  chmod 600 "$CLI_FILE"

  DS_CREATE_OUTPUT=$(
    jboss_cli --file="$CLI_FILE" 2>&1
  )
  DS_CREATE_RC=$?

  rm -f "$CLI_FILE"

  if [ "$DS_CREATE_RC" -ne 0 ]; then
    echo
    echo "ERROR: JBoss datasource creation failed."
    echo "Management name: $DS_SHORT"
    printf '%s\n' "$DS_CREATE_OUTPUT"
    echo
    echo "[STOP] DATASOURCE CREATION FAILED"
    exit 1
  fi

  DS_VERIFY_OUTPUT=$(
    jboss_cli       --command="/subsystem=datasources/data-source=$DS_SHORT:read-resource"       2>&1
  )
  DS_VERIFY_RC=$?

  if [ "$DS_VERIFY_RC" -ne 0 ] ||
     ! printf '%s\n' "$DS_VERIFY_OUTPUT" |
       grep -q '"outcome" => "success"'; then

    echo
    echo "ERROR: Datasource command completed, but the datasource"
    echo "could not be verified through JBoss management."
    echo "Management name: $DS_SHORT"
    printf '%s\n' "$DS_VERIFY_OUTPUT"
    echo
    echo "[STOP] DATASOURCE VERIFICATION FAILED"
    exit 1
  fi

  DS_STATE=CREATED
  echo "    Datasource created: $DS_SHORT"

elif [ "$DS_STATE" = "MATCH" ]; then
  rm -f "$CLI_FILE"

  echo "5/6 Reusing the existing JBoss EAP datasource"
  echo "    Datasource: $DS_SHORT"
  echo "    No datasource creation was required."

else
  echo "[STOP] Unexpected datasource state: $DS_STATE"
  exit 1
fi

echo "    Testing datasource connection"

DS_TEST_OUTPUT=$(
  jboss_cli     --command="/subsystem=datasources/data-source=$DS_SHORT:test-connection-in-pool"     2>&1
)
DS_TEST_RC=$?

if [ "$DS_TEST_RC" -ne 0 ] ||
   ! printf '%s\n' "$DS_TEST_OUTPUT" |
     grep -Fq '"result" => [true]'; then

  echo
  echo "ERROR: JBoss datasource connection test failed."
  echo "Management name: $DS_SHORT"
  printf '%s\n' "$DS_TEST_OUTPUT"
  echo
  echo "[STOP] DATASOURCE CONNECTION FAILED"
  exit 1
fi

echo "    Datasource connection: PASS"

echo "6/6 Building and deploying client"

echo "    Building: $NEW_DIR"

if ! (
  cd "$NEW_DIR" &&
  ./build.sh
); then
  echo
  echo "[STOP] CLIENT BUILD FAILED"
  exit 1
fi

SOURCE_WAR="$NEW_DIR/build/$APP_NAME.war"
DEPLOY_DIR="$JBOSS/standalone/deployments"
TARGET_WAR="$DEPLOY_DIR/$APP_NAME.war"

if [ ! -f "$SOURCE_WAR" ]; then
  echo
  echo "ERROR: Client build completed but expected WAR is missing."
  echo "Expected: $SOURCE_WAR"
  echo
  echo "[STOP] CLIENT WAR MISSING"
  exit 1
fi

echo "    Build: PASS"

if ! cp "$SOURCE_WAR" "$TARGET_WAR"; then
  echo
  echo "ERROR: Could not copy client WAR into JBoss deployments."
  echo "Source: $SOURCE_WAR"
  echo "Target: $TARGET_WAR"
  echo
  echo "[STOP] WAR DEPLOYMENT COPY FAILED"
  exit 1
fi

rm -f "$TARGET_WAR.failed" "$TARGET_WAR.deployed"

if ! touch "$TARGET_WAR.dodeploy"; then
  echo
  echo "ERROR: Could not create JBoss deployment marker."
  echo "Marker: $TARGET_WAR.dodeploy"
  echo
  echo "[STOP] DEPLOYMENT TRIGGER FAILED"
  exit 1
fi

echo "    Deployment initiated: $APP_NAME.war"
echo "    Waiting for JBoss deployment status"

DEPLOYMENT_OK=false
DEPLOY_ATTEMPT=0
DEPLOY_MAX_ATTEMPTS=30

while [ "$DEPLOY_ATTEMPT" -lt "$DEPLOY_MAX_ATTEMPTS" ]; do
  DEPLOY_ATTEMPT=$((DEPLOY_ATTEMPT + 1))

  if [ -f "$TARGET_WAR.failed" ]; then
    echo
    echo "ERROR: JBoss reported deployment failure."
    echo "Marker: $TARGET_WAR.failed"
    cat "$TARGET_WAR.failed"
    echo
    echo "[STOP] DEPLOYMENT FAILED"
    exit 1
  fi

  if DEPLOY_STATUS_OUTPUT=$(
    jboss_cli       --command="/deployment=$APP_NAME.war:read-attribute(name=status)"       2>/dev/null
  ); then
    if printf '%s\n' "$DEPLOY_STATUS_OUTPUT" |
       grep -Fq '"result" => "OK"'; then
      DEPLOY_STATUS=OK
    elif printf '%s\n' "$DEPLOY_STATUS_OUTPUT" |
         grep -Fq '"result" => "FAILED"'; then
      DEPLOY_STATUS=FAILED
    else
      DEPLOY_STATUS=
    fi
  else
    DEPLOY_STATUS=
  fi

  if [ "$DEPLOY_STATUS" = "OK" ]; then
    DEPLOYMENT_OK=true
    break
  fi

  if [ "$DEPLOY_STATUS" = "FAILED" ]; then
    echo
    echo "ERROR: JBoss deployment status is FAILED."
    echo "Deployment: $APP_NAME.war"
    echo
    echo "[STOP] DEPLOYMENT FAILED"
    exit 1
  fi

  sleep 1
done

if [ "$DEPLOYMENT_OK" != "true" ]; then
  echo
  echo "ERROR: Deployment did not reach OK status."
  echo "Deployment: $APP_NAME.war"
  echo "Last status: ${DEPLOY_STATUS:-unavailable}"
  echo
  echo "[STOP] DEPLOYMENT STATUS TIMEOUT"
  exit 1
fi

echo "    Deployment: PASS"

echo "    Running HTTP acceptance"

HTTP_URL="http://10.0.0.112:8080$CONTEXT_ROOT/"

HTTP_STATUS=$(
  curl -sS     -o /dev/null     -w '%{http_code}'     --max-time 10     "$HTTP_URL"
)
HTTP_RC=$?

if [ "$HTTP_RC" -ne 0 ]; then
  echo
  echo "ERROR: HTTP acceptance request failed."
  echo "URL: $HTTP_URL"
  echo "curl rc: $HTTP_RC"
  echo
  echo "[STOP] HTTP ACCEPTANCE FAILED"
  exit 1
fi

case "$HTTP_STATUS" in
  200|301|302|303|307|308)
    ;;
  *)
    echo
    echo "ERROR: Client returned an unacceptable HTTP status."
    echo "URL: $HTTP_URL"
    echo "HTTP status: $HTTP_STATUS"
    echo
    echo "[STOP] HTTP ACCEPTANCE FAILED"
    exit 1
    ;;
esac

echo "    HTTP: PASS ($HTTP_STATUS)"
echo "   5. DNS: point @@HOST@@ at the application server."
echo "   6. Confirm port @@PORT@@ is available behind the proxy."
echo "   7. Add https://@@HOST@@/* to the Google Maps allowed referrers."
echo "   Primary agent $AGENT_NAME was added to agent.profile."
echo "   Featured listings can be assigned after listings are loaded."
""";

    public static String script(Map<String, String> p) {
        String agentName = value(p, "client.agentName");

        return TEMPLATE
            .replace("@@NAME@@", oneLine(agentName))
            .replace("@@DATE@@", LocalDate.now().toString())
            .replace("@@NEW_DIR@@", shellQuote(PropertiesBuilder.installDir(p)))
            .replace("@@NEW_DB@@", shellQuote(PropertiesBuilder.dbName(p)))
            .replace("@@APP_USER@@", shellQuote(appUser(p)))
            .replace("@@DS_NAME@@", shellQuote(datasource(p)))
            .replace("@@CONTEXT_ROOT@@",
                     shellQuote(contextRoot(p)))
            .replace("@@SLUG@@", PropertiesBuilder.slug(p))
            .replace(
                "@@VIDEO_STORAGE_ROOT@@",
                shellQuote(
                    "/mnt/"
                    + PropertiesBuilder.slug(p)
                    + "-media/videos"
                )
            )
            .replace(
                "@@VIDEO_NFS_SERVER@@",
                shellQuote(
                    PropertiesBuilder.val(
                        p, "srv.video.nfsServer")))
            .replace(
                "@@VIDEO_NFS_EXPORT@@",
                shellQuote(
                    PropertiesBuilder.val(
                        p, "srv.video.nfsExport")))
            .replace(
                "@@VIDEO_NFS_CLIENT_ADDRESS@@",
                shellQuote(
                    PropertiesBuilder.val(
                        p, "srv.video.clientAddress")))
            .replace("@@HOST@@", PropertiesBuilder.host(p))
            .replace("@@PORT@@", PropertiesBuilder.port(p))
            .replace("@@AGENT_SLUG@@", shellQuote(PropertiesBuilder.slug(p)))
            .replace("@@AGENT_NAME@@", shellQuote(agentName))
            .replace("@@AGENT_FIRST_NAME@@", shellQuote(firstName(agentName)))
            .replace("@@AGENT_LAST_NAME@@", shellQuote(lastName(agentName)))
            .replace("@@AGENT_TITLE@@", shellQuote(value(p, "client.agentTitle")))
            .replace("@@AGENT_ROLE@@", shellQuote(value(p, "client.agentRole")))
            .replace("@@AGENT_LICENSE@@", shellQuote(value(p, "client.agentLicense")))
            .replace("@@AGENT_BROKERAGE@@", shellQuote(value(p, "client.brokerageName")))
            .replace("@@AGENT_BIO@@", shellQuote(value(p, "client.agentBio")))
            .replace("@@AGENT_PHOTO@@", shellQuote(value(p, "client.agentPhoto")))
            .replace("@@AGENT_PHONE@@", shellQuote(value(p, "client.phone")))
            .replace("@@AGENT_EMAIL@@", shellQuote(value(p, "client.email")))
            .replace("@@AGENT_ADDRESS@@", shellQuote(value(p, "client.address")))
            .replace("@@AGENT_WEBSITE@@", shellQuote(value(p, "client.baseUrl")))
            .replace("@@AGENT_SERVICE_AREAS@@", shellQuote(value(p, "client.serviceAreas")))
            .replace("@@AGENT_REGIONS@@", shellQuote(regions(p)))
            .replace("@@AGENT_INSTAGRAM@@", shellQuote(value(p, "client.instagram")))
            .replace("@@AGENT_FACEBOOK@@", shellQuote(value(p, "client.facebook")))
            .replace("@@AGENT_LINKEDIN@@", shellQuote(value(p, "client.linkedin")))
            .replace("@@AGENT_YOUTUBE@@", shellQuote(value(p, "client.youtube")))
            .replace("@@AGENT_ZILLOW@@", shellQuote(value(p, "client.zillow")))
            .replace("@@AGENT_REALTOR_COM@@", shellQuote(value(p, "client.realtorCom")))
            .replace("@@FEATURE_AGENT_HOMEPAGE@@", featureValue(p, "agentHomepage"))
            .replace("@@FEATURE_SEARCH@@", featureValue(p, "search"))
            .replace("@@FEATURE_COMMUNITIES@@", featureValue(p, "communities"))
            .replace("@@FEATURE_FEATURED_LISTINGS@@", featureValue(p, "featuredListings"));
    }

    private static String value(Map<String, String> p, String key) {
        String submitted = PropertiesBuilder.val(p, key);
        return submitted.isEmpty() ? Defaults.get(key) : submitted;
    }

    private static String featureValue(Map<String, String> p, String key) {
        return "on".equals(p.get("feature." + key)) ? "true" : "false";
    }

    private static String regions(Map<String, String> p) {
        List<String> selected = new ArrayList<>();
        if ("on".equals(p.get("region.dc"))) selected.add("dc");
        if ("on".equals(p.get("region.md"))) selected.add("md");
        if ("on".equals(p.get("region.va"))) selected.add("va");
        return selected.isEmpty() ? "dc,md,va" : String.join(",", selected);
    }

    private static String firstName(String displayName) {
        String name = oneLine(displayName).trim();
        if (name.isEmpty()) return "";
        int separator = name.indexOf(' ');
        return separator < 0 ? name : name.substring(0, separator).trim();
    }

    private static String lastName(String displayName) {
        String name = oneLine(displayName).trim();
        if (name.isEmpty()) return "";
        int separator = name.indexOf(' ');
        if (separator < 0) return name;
        String last = name.substring(separator + 1).trim();
        return last.isEmpty() ? name : last;
    }

    private static String oneLine(String value) {
        if (value == null) return "";
        StringBuilder result = new StringBuilder();
        for (char character : value.toCharArray()) {
            result.append(character < 32 ? ' ' : character);
        }
        return result.toString();
    }

    private static String shellQuote(String value) {
        String safe = value == null ? "" : value;
        return "'" + safe.replace("'", "'\"'\"'") + "'";
    }

private static String contextRoot(Map<String, String> p) {
    return PropertiesBuilder.contextRoot(p);
}

    private static String datasource(Map<String, String> p) {
        String configured = PropertiesBuilder.val(p, "client.datasourceName");
        return configured.isEmpty() ? PropertiesBuilder.defaultDatasource(p) : configured;
    }

    /** UPDATE_EXISTING build-only artifact. This path never provisions DB/JBoss resources. */
    /** Guarded client-specific NFS mount provisioning and validation artifact. */
    public static String videoMountScript(Map<String, String> p) {
        return """
#!/usr/bin/env bash
set -u
fail(){ echo "FAIL: $*" >&2; exit 1; }
pass(){ echo "PASS: $*"; }
[ "$(id -u)" -eq 0 ] || fail 'run as root'
TARGET=@@TARGET@@
SOURCE=@@SOURCE@@
ENTRY="$SOURCE $TARGET nfs4 rw,vers=4.2,proto=tcp,hard,_netdev,nofail,x-systemd.automount,x-systemd.device-timeout=15s 0 0"
case "$TARGET" in /mnt/*-media/videos) ;; *) fail 'unsafe video target' ;; esac
for x in findmnt systemctl awk grep mkdir cp date; do command -v "$x" >/dev/null 2>&1 || fail "$x unavailable"; done
mkdir -p "$TARGET" || fail 'cannot create mountpoint'
EXISTING=$(awk -v d="$TARGET" '$2==d {print; exit}' /etc/fstab)
if [ -n "$EXISTING" ] && [ "$EXISTING" != "$ENTRY" ]; then
  echo "existing=$EXISTING" >&2; echo "expected=$ENTRY" >&2; fail 'conflicting fstab target'
fi
if [ -z "$EXISTING" ]; then
  BACKUP="/root/fstab.before-video-mount-$(date +%Y%m%d-%H%M%S)"
  cp -a /etc/fstab "$BACKUP" || fail 'fstab backup failed'
  printf '%s\n' "$ENTRY" >> /etc/fstab || fail 'fstab update failed'
  echo "FSTAB_BACKUP=$BACKUP"
fi
findmnt --verify >/dev/null || fail 'fstab verification failed'
systemctl daemon-reload || fail 'systemd daemon-reload failed'
UNIT=$(systemd-escape --path --suffix=automount "$TARGET")
systemctl start "$UNIT" || fail 'automount start failed'
ls "$TARGET" >/dev/null || fail 'automount trigger failed'
ACTUAL_SOURCE=$(findmnt -rn --mountpoint "$TARGET" -o SOURCE | tail -n 1)
ACTUAL_TYPE=$(findmnt -rn --mountpoint "$TARGET" -o FSTYPE | tail -n 1)
[ "$ACTUAL_SOURCE" = "$SOURCE" ] || fail "source mismatch: $ACTUAL_SOURCE"
case "$ACTUAL_TYPE" in nfs|nfs4) ;; *) fail "filesystem is not NFS: $ACTUAL_TYPE" ;; esac
[ -r "$TARGET" ] && [ -w "$TARGET" ] && [ -x "$TARGET" ] || fail 'mountpoint permissions incomplete'
pass 'client video mount provisioned and validated'
echo "source=$SOURCE"
echo "target=$TARGET"
echo 'DATABASE_ACCESSED=NO'
echo 'JBOSS_MODIFIED=NO'
echo 'WAR_DEPLOYED=NO'
"""
            .replace("@@TARGET@@", shellQuote("/mnt/" + PropertiesBuilder.slug(p) + "-media/videos"))
            .replace("@@SOURCE@@", shellQuote(PropertiesBuilder.val(p, "srv.video.nfsServer") + ":" + PropertiesBuilder.val(p, "srv.video.nfsExport")));
    }

    public static String updateExistingBuildOnlyScript() {
        return "#!/usr/bin/env bash\n# UPDATE_EXISTING build-only path.\n# Usage: update-existing-client-build-only.sh EXISTING_WAR CANONICAL_SOURCE OUTPUT_WAR\nset -u\nfail(){ echo \"FAIL: $*\" >&2; exit 1; }\npass(){ echo \"PASS: $*\"; }\n[ \"$#\" -eq 3 ] || fail 'usage: EXISTING_WAR CANONICAL_SOURCE OUTPUT_WAR'\nEXISTING_WAR=$1\nCANONICAL_SOURCE=$2\nOUTPUT_WAR=$3\n[ -f \"$EXISTING_WAR\" ] || fail 'existing client WAR not found'\n[ -d \"$CANONICAL_SOURCE/src\" ] && [ -d \"$CANONICAL_SOURCE/web\" ] || fail 'canonical source tree invalid'\ncase \"$OUTPUT_WAR\" in /*.war) ;; *) fail 'output must be an absolute .war path' ;; esac\nfor x in unzip zipinfo tar grep sed awk sha256sum comm mktemp; do command -v \"$x\" >/dev/null 2>&1 || fail \"$x unavailable\"; done\nWORK=$(mktemp -d /tmp/update-existing-client.XXXXXX) || fail 'cannot create workspace'\ntrap 'rm -rf \"$WORK\"' EXIT\nOLD=\"$WORK/existing\"; NEW=\"$WORK/client\"; CHECK=\"$WORK/check\"\nmkdir -p \"$OLD\" \"$NEW\" \"$CHECK\"\nunzip -qq \"$EXISTING_WAR\" -d \"$OLD\" || fail 'cannot extract existing WAR'\nPROPS=\"$OLD/WEB-INF/client.properties\"\n[ -f \"$PROPS\" ] || fail 'existing WAR lacks WEB-INF/client.properties'\nDS=$(sed -n 's/^client.datasourceName=//p' \"$PROPS\" | tail -n 1)\nNAME=$(sed -n 's/^client.agentName=//p' \"$PROPS\" | tail -n 1)\nBUSINESS=$(sed -n 's/^client.businessName=//p' \"$PROPS\" | tail -n 1)\nCONTEXT=$(sed -n 's/^client.contextRoot=//p' \"$PROPS\" | tail -n 1)\n[ -n \"$DS\" ] || fail 'client.datasourceName is required for UPDATE_EXISTING'\n[ -n \"$NAME\" ] || fail 'client.agentName is required for UPDATE_EXISTING'\n[ -n \"$BUSINESS\" ] || fail 'client.businessName is required for UPDATE_EXISTING'\ncase \"$DS\" in java:/jdbc/*) ;; *) fail 'invalid client.datasourceName' ;; esac\npass 'existing client identity contract loaded'\ntar -C \"$CANONICAL_SOURCE\" --exclude=./build --exclude='*.bak*' --exclude='*Harness.java' --exclude=./.git -cf - . | tar -C \"$NEW\" -xf -\ncp \"$PROPS\" \"$NEW/web/WEB-INF/client.properties\"\npass 'canonical platform copied and existing client.properties overlaid'\n# Preserve client-owned assets: existing-only paths and same-path content that differs.\nfind \"$OLD\" -type f -path '*/assets/*' -print | sed \"s#^$OLD/##\" | sort > \"$WORK/old-assets\"\nfind \"$NEW/web\" -type f -path '*/assets/*' -print | sed \"s#^$NEW/web/##\" | sort > \"$WORK/new-assets\"\nwhile IFS= read -r rel; do\n  [ -n \"$rel\" ] || continue\n  preserve=NO\n  if [ ! -f \"$NEW/web/$rel\" ]; then preserve=YES\n  elif [ \"$(sha256sum \"$OLD/$rel\" | awk '{print $1}')\" != \"$(sha256sum \"$NEW/web/$rel\" | awk '{print $1}')\" ]; then preserve=YES\n  fi\n  if [ \"$preserve\" = YES ]; then mkdir -p \"$(dirname \"$NEW/web/$rel\")\"; cp -p \"$OLD/$rel\" \"$NEW/web/$rel\"; echo \"PRESERVED_ASSET=$rel\"; fi\ndone < \"$WORK/old-assets\"\npass 'existing-client asset overlay applied'\n# Preserve context root and set application name from existing deployment filename.\nAPP_NAME=$(basename \"$EXISTING_WAR\" .war)\nsed -i \"s/^APP_NAME=.*/APP_NAME='$APP_NAME'/\" \"$NEW/build.sh\" || fail 'cannot set APP_NAME'\nif [ -n \"$CONTEXT\" ]; then\n  cat > \"$NEW/web/WEB-INF/jboss-web.xml\" <<XML\n<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<jboss-web xmlns=\"http://www.jboss.com/xml/ns/javaee\">\n  <context-root>$CONTEXT</context-root>\n</jboss-web>\nXML\nfi\n[ -x \"$NEW/prepare-persistence.sh\" ] || fail 'prepare-persistence.sh missing or not executable'\n(cd \"$NEW\" && ./prepare-persistence.sh) || fail 'prepare-persistence.sh failed'\ngrep -RqsF \"$DS\" \"$NEW/web/WEB-INF/classes/META-INF/persistence.xml\" || fail 'persistence.xml does not use imported datasource'\npass 'datasource and context contracts applied'\n# Identity-critical template leakage is fatal before build.\nLEAK_RE='Jennifer Snell|Snell Group|SnellDS|snelldb|snell[.]com|555-0100'\nif grep -aRInE \"$LEAK_RE\" \"$NEW/src\" \"$NEW/web\" --include='*.java' --include='*.jsp' --include='*.xml' --include='*.js' --include='*.css' --include='*.properties' > \"$WORK/prebuild-leaks\"; then\n  cat \"$WORK/prebuild-leaks\"; fail 'template-client leakage remains before build'\nfi\npass 'pre-build template leakage gate passed'\n(cd \"$NEW\" && ./build.sh) || fail 'client build failed'\nBUILT=\"$NEW/build/$APP_NAME.war\"\n[ -f \"$BUILT\" ] || fail 'expected client WAR missing'\nunzip -qq \"$BUILT\" -d \"$CHECK\" || fail 'candidate WAR extraction failed'\ncmp -s \"$PROPS\" \"$CHECK/WEB-INF/client.properties\" || fail 'packaged client.properties differs from existing authority'\ngrep -RqsF \"$DS\" \"$CHECK/WEB-INF/classes/META-INF/persistence.xml\" || fail 'packaged persistence datasource mismatch'\nif grep -aRInE \"$LEAK_RE\" \"$CHECK\" > \"$WORK/war-leaks\" 2>/dev/null; then cat \"$WORK/war-leaks\"; fail 'template-client leakage remains in WAR'; fi\n# Confirm every existing-client-owned asset survived packaging.\nwhile IFS= read -r rel; do\n  [ -n \"$rel\" ] || continue\n  if [ ! -f \"$CANONICAL_SOURCE/web/$rel\" ] || [ \"$(sha256sum \"$OLD/$rel\"|awk '{print $1}')\" != \"$(sha256sum \"$CANONICAL_SOURCE/web/$rel\"|awk '{print $1}')\" ]; then\n    [ -f \"$CHECK/$rel\" ] || fail \"preserved asset missing from WAR: $rel\"\n    [ \"$(sha256sum \"$OLD/$rel\"|awk '{print $1}')\" = \"$(sha256sum \"$CHECK/$rel\"|awk '{print $1}')\" ] || fail \"preserved asset changed: $rel\"\n  fi\ndone < \"$WORK/old-assets\"\nmkdir -p \"$(dirname \"$OUTPUT_WAR\")\"\ncp \"$BUILT\" \"$OUTPUT_WAR\"\nsha256sum \"$OUTPUT_WAR\"\npass 'UPDATE_EXISTING build-only candidate produced'\necho 'DATABASE_ACCESSED=NO'\necho 'DATABASE_MODIFIED=NO'\necho 'DATASOURCE_CREATED=NO'\necho 'DATASOURCE_MODIFIED=NO'\necho 'JBOSS_MODIFIED=NO'\necho 'WAR_DEPLOYED=NO'\n";
    }
}
