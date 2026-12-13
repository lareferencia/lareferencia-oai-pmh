/*******************************************************************************
 * Copyright (c) 2013, 2019 LA Referencia / Red CLARA and others
 *
 * This file is part of LRHarvester v4.x software
 *
 *  This program is free software: you can redistribute it and/or modify
 *     it under the terms of the GNU General Public License as published by
 *     the Free Software Foundation, either version 3 of the License, or
 *     (at your option) any later version.
 *
 *     This program is distributed in the hope that it will be useful,
 *     but WITHOUT ANY WARRANTY; without even the implied warranty of
 *     MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *     GNU General Public License for more details.
 *
 *     You should have received a copy of the GNU General Public License
 *     along with this program.  If not, see <https://www.gnu.org/licenses/>.
 *     
 *     For any further information please contact
 *     Lautaro Matas <lmatas@gmail.com>
 *******************************************************************************/
package org.lareferencia.xoai.util;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.Date;
import java.util.Locale;

/** Request bounds use day or second precision. Existing XOAI tokens also carry milliseconds. */
public final class DateUtils {
    private static final DateTimeFormatter SECOND = utcFormat("uuuu-MM-dd'T'HH:mm:ss'Z'");
    private static final DateTimeFormatter MILLIS = utcFormat("uuuu-MM-dd'T'HH:mm:ss.SSS'Z'");

    private DateUtils() { }

    private static DateTimeFormatter utcFormat(String pattern) {
        return DateTimeFormatter.ofPattern(pattern, Locale.ROOT)
                .withResolverStyle(ResolverStyle.STRICT).withZone(ZoneOffset.UTC);
    }

    /** Expand a day before XOAI loses the distinction between a day and explicit midnight. */
    public static String requestBound(String value, boolean upper) {
        if ((value.length() != 10 && value.length() != 20) || value.startsWith("0000")) {
            throw new DateTimeException("Expected a UTC day or second");
        }
        if (value.length() == 10) {
            LocalDate.parse(value);
            return value + (upper ? "T23:59:59Z" : "T00:00:00Z");
        }
        LocalDateTime.parse(value, SECOND);
        return value;
    }

    public static String format(Date date) {
        return MILLIS.format(date.toInstant());
    }

    public static Date parse(String value) {
        if ((value.length() != 20 && value.length() != 24) || value.startsWith("0000")) {
            throw new DateTimeException("Expected a UTC token timestamp");
        }
        DateTimeFormatter format = value.length() == 20 ? SECOND : MILLIS;
        return Date.from(LocalDateTime.parse(value, format).toInstant(ZoneOffset.UTC));
    }
}
