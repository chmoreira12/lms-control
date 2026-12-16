#!/bin/sh
# Run explicitly once against a fresh, empty Moodle database as www-data.
set -eu
: "${MOODLE_ADMIN_PASSWORD:?Set MOODLE_ADMIN_PASSWORD}"
cd /var/www/html
exec php admin/cli/install_database.php --agree-license --lang=en \
    --adminuser=admin --adminpass="$MOODLE_ADMIN_PASSWORD" \
    --adminemail=admin@example.invalid --fullname="LMS Control Lab" --shortname=LMSLAB
