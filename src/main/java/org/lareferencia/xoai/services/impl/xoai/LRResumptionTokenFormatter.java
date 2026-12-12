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
package org.lareferencia.xoai.services.impl.xoai;

import com.lyncode.xoai.dataprovider.core.ResumptionToken;
import com.lyncode.xoai.dataprovider.exceptions.BadResumptionToken;
import com.lyncode.xoai.dataprovider.services.api.ResumptionTokenFormatter;

import org.lareferencia.xoai.util.DateUtils;

import java.time.DateTimeException;
import java.util.Date;

public class LRResumptionTokenFormatter implements ResumptionTokenFormatter {
    @Override
    public ResumptionToken parse(String token) throws BadResumptionToken {
        if (token == null) return new ResumptionToken();
        String[] parts = token.split("/", -1);
        if (parts.length != 5 || !parts[4].matches("[0-9]+")) throw new BadResumptionToken();

        try {
            int offset = Integer.parseInt(parts[4]);
            String prefix = parts[0].isEmpty() ? null : parts[0];
            String set = parts[3].isEmpty() ? null : parts[3];
            Date from = parts[1].isEmpty() ? null : DateUtils.parse(parts[1]);
            Date until = parts[2].isEmpty() ? null : DateUtils.parse(parts[2]);
            if (from != null && until != null && from.after(until)) throw new BadResumptionToken();
            return new ResumptionToken(offset, prefix, set, from, until);
        } catch (NumberFormatException | DateTimeException invalidToken) {
            throw new BadResumptionToken();
        }
    }

    @Override
    public String format(ResumptionToken resumptionToken) {
        String result = "";
        if (resumptionToken.hasMetadataPrefix())
            result += resumptionToken.getMetadataPrefix();
        result += "/";
        if (resumptionToken.hasFrom())
            result += DateUtils.format(resumptionToken.getFrom());
        result += "/";
        if (resumptionToken.hasUntil())
            result += DateUtils.format(resumptionToken.getUntil());
        result += "/";
        if (resumptionToken.hasSet())
            result += resumptionToken.getSet();
        result += "/";
        result += resumptionToken.getOffset();
        return result;
    }

}
