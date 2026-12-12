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
package org.lareferencia.xoai.controller;

import com.lyncode.xoai.dataprovider.OAIDataProvider;
import com.lyncode.xoai.dataprovider.OAIRequestParameters;
import com.lyncode.xoai.dataprovider.core.XOAIManager;
import com.lyncode.xoai.dataprovider.exceptions.InvalidContextException;
import com.lyncode.xoai.dataprovider.exceptions.OAIException;
import com.lyncode.xoai.dataprovider.exceptions.WritingXmlException;
import com.lyncode.xoai.dataprovider.services.api.RepositoryConfiguration;
import com.lyncode.xoai.dataprovider.xml.XmlOutputContext;
import com.lyncode.xoai.dataprovider.xml.oaipmh.OAIPMH;
import com.lyncode.xoai.dataprovider.xml.oaipmh.OAIPMHerrorType;
import com.lyncode.xoai.dataprovider.xml.oaipmh.OAIPMHerrorcodeType;
import com.lyncode.xoai.dataprovider.xml.oaipmh.OAIPMHtype;
import com.lyncode.xoai.dataprovider.xml.oaipmh.RequestType;

import org.apache.log4j.Logger;
import org.lareferencia.xoai.util.DateUtils;
import org.lareferencia.xoai.services.api.config.XOAIManagerResolver;
import org.lareferencia.xoai.services.api.config.XOAIManagerResolverException;
import org.lareferencia.xoai.services.api.context.ContextService;
import org.lareferencia.xoai.services.api.context.ContextServiceException;
import org.lareferencia.xoai.Context;
import org.lareferencia.xoai.services.api.xoai.IdentifyResolver;
import org.lareferencia.xoai.services.api.xoai.ItemRepositoryResolver;
import org.lareferencia.xoai.services.api.xoai.SetRepositoryResolver;
import org.lareferencia.xoai.services.impl.xoai.LRResumptionTokenFormatter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import javax.xml.stream.XMLStreamException;

import java.io.IOException;
import java.io.OutputStream;
import java.time.DateTimeException;
import java.util.Date;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static java.util.Arrays.asList;
import static jakarta.servlet.http.HttpServletResponse.SC_BAD_REQUEST;
import static org.apache.log4j.Logger.getLogger;

/**
 * 
 * @author Lyncode Development Team <dspace@lyncode.com>
 */
@Controller
public class LROAIDataProvider
{
    private static final Logger log = getLogger(LROAIDataProvider.class);

    @Autowired ContextService contextService;
    @Autowired XOAIManagerResolver xoaiManagerResolver;
    @Autowired ItemRepositoryResolver itemRepositoryResolver;
    @Autowired IdentifyResolver identifyResolver;
    @Autowired SetRepositoryResolver setRepositoryResolver;

    private LRResumptionTokenFormatter resumptionTokenFormat = new LRResumptionTokenFormatter();

    @RequestMapping("/")
    public String indexAction (HttpServletResponse response, Model model) throws ServletException {
        try {
            XOAIManager manager = xoaiManagerResolver.getManager();
            model.addAttribute("contexts", manager.getContextManager().getContexts());
            response.setStatus(SC_BAD_REQUEST);
        } catch (XOAIManagerResolverException e) {
            throw new ServletException("Unable to load XOAI manager, please, try again.", e);
        }
        return "index";
    }

    @RequestMapping("/{context}")
    public String contextAction (Model model, HttpServletRequest request, HttpServletResponse response, @PathVariable("context") String xoaiContext) throws IOException, ServletException {
        Context context = null;
        try {
            request.setCharacterEncoding("UTF-8");
            context = contextService.getContext();
            context.setRequest(request);

            XOAIManager manager = xoaiManagerResolver.getManager();
            
            RepositoryConfiguration identify = identifyResolver.getIdentify();

            OAIDataProvider dataProvider = new OAIDataProvider(manager, xoaiContext,
                    identify,
                    setRepositoryResolver.getSetRepository(),
                    itemRepositoryResolver.getItemRepository(),
                    resumptionTokenFormat);

            OutputStream out = response.getOutputStream();
            Map<String, List<String>> parameters = buildParametersMap(request);

            response.setContentType("application/xml");
            response.setCharacterEncoding("UTF-8");

            OAIPMH envelope = handleRequest(dataProvider, parameters, manager, identify.getBaseUrl());
            XmlOutputContext xml = XmlOutputContext.emptyContext(out);
            xml.getWriter().writeStartDocument();
            envelope.write(xml);
            xml.getWriter().writeEndDocument();
            xml.getWriter().flush();
            xml.getWriter().close();
            out.flush();
            out.close();

            closeContext(context);

        } catch (InvalidContextException e) {
            log.debug(e.getMessage(), e);
            return indexAction(response, model);
        } catch (ContextServiceException e) {
            log.error(e.getMessage(), e);
            closeContext(context);
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "Unexpected error while writing the output. For more information visit the log files.");
        } catch (XOAIManagerResolverException e) {
            throw new ServletException("OAI 2.0 wasn't correctly initialized, please check the log for previous errors", e);
        } catch (OAIException e) {
            log.error(e.getMessage());
            log.debug(e.getMessage(), e);
            closeContext(context);
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "Unexpected error. For more information visit the log files.");
        } catch (WritingXmlException e) {
            log.error(e.getMessage(), e);
            closeContext(context);
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "Unexpected error while writing the output. For more information visit the log files.");
        } catch (XMLStreamException e) {
            log.error(e.getMessage(), e);
            closeContext(context);
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "Unexpected error while writing the output. For more information visit the log files.");
        } catch (IllegalStateException e) {
            log.error("OAI service unavailable", e);
            if (!response.isCommitted()) {
                response.sendError(HttpServletResponse.SC_SERVICE_UNAVAILABLE, "OAI service unavailable");
            }
        } finally {
            closeContext(context);
        }

        return null; // response without content
    }

    private static OAIPMH handleRequest(OAIDataProvider provider, Map<String, List<String>> parameters,
            XOAIManager manager, String baseUrl) throws OAIException {
        if (!normalizeDates(parameters)) {
            return protocolError(manager, baseUrl, OAIPMHerrorcodeType.BAD_ARGUMENT,
                    "Expected an ordered UTC date range with matching day or second precision.");
        }
        List<String> tokens = parameters.get("resumptionToken");
        if (tokens == null) return provider.handle(new OAIRequestParameters(parameters));
        if (tokens.size() != 1 || parameters.size() > 2) {
            return protocolError(manager, baseUrl, OAIPMHerrorcodeType.BAD_ARGUMENT,
                    "A resumptionToken must be the only argument besides the verb.");
        }
        // ListSets is the only verb whose tokens have no metadata prefix.
        String token = tokens.get(0);
        boolean listSets = List.of("ListSets").equals(parameters.get("verb"));
        if (token.isEmpty() || (listSets ? !token.startsWith("////") : token.startsWith("/"))) {
            return protocolError(manager, baseUrl, OAIPMHerrorcodeType.BAD_RESUMPTION_TOKEN,
                    "The token does not match the requested list.");
        }
        OAIPMH envelope = provider.handle(new OAIRequestParameters(parameters));
        OAIPMHtype info = envelope.getInfo();
        // XOAI reports an empty continuation as an empty initial search or an empty ListSets.
        if (info.getError().stream().anyMatch(e -> e.getCode() == OAIPMHerrorcodeType.NO_RECORDS_MATCH)
                || (info.getListSets() != null && info.getListSets().getSet().isEmpty())) {
            return protocolError(manager, baseUrl, OAIPMHerrorcodeType.BAD_RESUMPTION_TOKEN,
                    "The requested page is no longer available.");
        }
        return envelope;
    }

    // XOAI parses dates leniently. Check the original precision before expanding day bounds.
    private static boolean normalizeDates(Map<String, List<String>> parameters) {
        List<String> from = parameters.get("from");
        List<String> until = parameters.get("until");
        if (from == null && until == null) return true;
        if ((from != null && from.size() != 1) || (until != null && until.size() != 1)) return false;
        if (from != null && until != null && from.get(0).length() != until.get(0).length()) return false;
        try {
            String lower = from == null ? null : DateUtils.requestBound(from.get(0), false);
            String upper = until == null ? null : DateUtils.requestBound(until.get(0), true);
            if (lower != null && upper != null && lower.compareTo(upper) > 0) return false;
            if (lower != null) parameters.put("from", List.of(lower));
            if (upper != null) parameters.put("until", List.of(upper));
            return true;
        } catch (DateTimeException invalidDate) {
            return false;
        }
    }

    // Use the same XML writer as XOAI and never echo invalid arguments.
    private static OAIPMH protocolError(XOAIManager manager, String baseUrl, OAIPMHerrorcodeType code,
            String message) {
        RequestType request = new RequestType();
        request.setValue(baseUrl);
        OAIPMHerrorType error = new OAIPMHerrorType();
        error.setCode(code);
        error.setValue(message);
        OAIPMHtype response = new OAIPMHtype();
        response.setRequest(request);
        response.setResponseDate(new Date());
        response.getError().add(error);
        OAIPMH envelope = new OAIPMH(manager);
        envelope.setInfo(response);
        return envelope;
    }

    private void closeContext(Context context) {
        if (context != null)
            context.abort();
    }

	private Map<String, List<String>> buildParametersMap(
			HttpServletRequest request) {
		Map<String, List<String>> map = new HashMap<String, List<String>>();
		Enumeration names = request.getParameterNames();
		while (names.hasMoreElements()) {
			String name = (String) names.nextElement();
			String[] values = request.getParameterValues(name);
			map.put(name, asList(values));
		}
		return map;
	}

}
