FROM moodlehq/moodle-php-apache:8.3

# Pin Moodle source release; the PHP image tag tracks its supported minor series.
RUN git clone --depth 1 --branch v4.5.17 https://github.com/moodle/moodle.git /tmp/moodle \
    && cp -a /tmp/moodle/. /var/www/html/ \
    && rm -rf /tmp/moodle /var/www/html/.git \
    && chown -R root:root /var/www/html \
    && mkdir -p /var/www/moodledata /opt/lms \
    && chown www-data:www-data /var/www/moodledata \
    && chmod 0770 /var/www/moodledata

COPY config.php /var/www/html/config.php
COPY install.sh /opt/lms/install.sh
COPY seed.php /opt/lms/seed.php
COPY provision-site-probe.php /opt/lms/provision-site-probe.php
COPY local.ini /usr/local/etc/php/conf.d/99-lms-control.ini
WORKDIR /var/www/html
