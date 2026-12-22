<?xml version="1.0" encoding="UTF-8" ?>
<!--


    The contents of this file are subject to the license and copyright
    detailed in the LICENSE and NOTICE files at the root of the source
    tree and available online at

    http://www.dspace.org/license/
        Developed by DSpace @ Lyncode <dspace@lyncode.com>

        > http://www.openarchives.org/OAI/2.0/oai_dc.xsd

 -->
<xsl:stylesheet
        xmlns:xsl="http://www.w3.org/1999/XSL/Transform"
        xmlns:doc="http://www.lyncode.com/xoai"
        version="1.0">
        <xsl:output omit-xml-declaration="yes" method="xml" indent="yes" />

        <xsl:template match="/">
                <oai_dc:dc xmlns:oai_dc="http://www.openarchives.org/OAI/2.0/oai_dc/"
                        xmlns:dc="http://purl.org/dc/elements/1.1/"
                        xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
                        xsi:schemaLocation="http://www.openarchives.org/OAI/2.0/oai_dc/ http://www.openarchives.org/OAI/2.0/oai_dc.xsd">
                        <xsl:variable name="dc" select="doc:metadata/doc:element[@name='dc']"/>
                        <xsl:variable name="excludedContributors" select="(
                                'authorID', 'authorLattes', 'advisor1ID', 'advisor1Lattes',
                                'advisor2ID', 'advisor2Lattes', 'advisor-co1ID', 'advisor-co1Lattes',
                                'advisor-co2ID', 'advisor-co2Lattes', 'referee1ID', 'referee1Lattes',
                                'referee2ID', 'referee2Lattes', 'referee3ID', 'referee3Lattes',
                                'referee4ID', 'referee4Lattes', 'referee5ID', 'referee5Lattes')"/>

                        <xsl:variable name="values" as="element()*" version="2.0">
                                <!-- Visit direct values and eligible branches together to preserve document order. -->
                                <xsl:for-each select="('title', 'creator', 'contributor', 'subject', 'description',
                                                       'date', 'type', 'identifier', 'language', 'relation', 'rights',
                                                       'format', 'coverage', 'publisher', 'source')">
                                        <xsl:variable name="term" select="."/>
                                        <xsl:variable name="branches" select="$dc/doc:element[@name=$term]/doc:element
                                                [not($term='description' and @name='provenance')]
                                                [not($term='contributor' and @name=$excludedContributors)]"/>
                                        <xsl:for-each select="$dc/doc:element[@name=$term]/doc:field[@name='value'] | $branches">
                                                <xsl:variable name="output" select="
                                                    if ($term='contributor' and @name='author') then 'creator'
                                                    else $term"/>
                                                <xsl:for-each select="self::doc:field | doc:field[@name='value'] | doc:element/doc:field[@name='value']">
                                                        <xsl:element name="dc:{$output}">
                                                                <xsl:call-template name="literal"/>
                                                        </xsl:element>
                                                </xsl:for-each>
                                        </xsl:for-each>
                                </xsl:for-each>
                                <xsl:for-each select="doc:metadata/doc:element[@name='bitstreams']/doc:element[@name='bitstream']/doc:field[@name='format']">
                                        <dc:format><xsl:value-of select="."/></dc:format>
                                </xsl:for-each>
                        </xsl:variable>
                        <!-- Compare the published language case-insensitively and preserve the first spelling. -->
                        <xsl:for-each-group version="2.0" select="$values"
                                group-by="concat(local-name(), '|', lower-case(@xml:lang), '|', string(.))">
                                <xsl:sequence select="."/>
                        </xsl:for-each-group>

                        <about>
                        <provenance>
       			<xsl:variable name="harvestDate" select="doc:metadata/doc:element[@name='repository']/doc:field[@name='harvestDate']"/>
			<xsl:variable name="recordStatus" select="doc:metadata/doc:element[@name='repository']/doc:field[@name='altered']"/>
                        <xsl:variable name="repositoryFullName" select="doc:metadata/doc:element[@name='repository']/doc:field[@name='name']"/>
                        <xsl:variable name="repoNameLength" select="string-length(tokenize(//*[contains(text(),'reponame')], ':')[2])"/>
                        <xsl:variable name="openDoarId" select="tokenize(doc:metadata/doc:element[@name='repository']/doc:field[@name='repositoryID'], ':')[2]"/>
                        <originDescription altered="{$recordStatus}" harvestDate="{$harvestDate}">           
                	        <baseURL><xsl:value-of select="doc:metadata/doc:element[@name='repository']/doc:field[@name='baseURL']"/></baseURL>
				<identifier><xsl:value-of select="doc:metadata/doc:element[@name='others']/doc:field[@name='identifier']"/></identifier>
				<datestamp><xsl:value-of select="doc:metadata/doc:element[@name='others']/doc:field[@name='lastModifyDate']"/></datestamp>
			        <metadataNamespace><xsl:text>http://www.openarchives.org/OAI/2.0/oai_dc/</xsl:text></metadataNamespace>
                                <xsl:choose>
                                        <xsl:when test="matches($openDoarId,'\d+')">
                      		                <repositoryID><xsl:value-of select="doc:metadata/doc:element[@name='repository']/doc:field[@name='repositoryID']"/></repositoryID>
                                        </xsl:when>
                                        <xsl:otherwise>
                                                <repositoryID></repositoryID>
                                        </xsl:otherwise>
                                </xsl:choose>
  			        <xsl:choose>
  					<xsl:when test="string-length(normalize-space($repositoryFullName))>3">
	                        		<repositoryName><xsl:value-of select="$repositoryFullName"/></repositoryName>
					</xsl:when>
                                        <xsl:otherwise>
                                                <xsl:if test="$repoNameLength!=0">
                                                        <repositoryName><xsl:value-of select="concat(tokenize(//*[contains(text(),'reponame')], ':')[2], concat(' - ', tokenize(//*[contains(text(),'instname')], ':')[2]))"/></repositoryName>
                                                </xsl:if>
                                                <xsl:if test="repoNameLength=0">
                                                        <repositoryName></repositoryName>
				                </xsl:if>
                                        </xsl:otherwise>        
                                </xsl:choose>
                        </originDescription>
                        </provenance>
                        </about>
                </oai_dc:dc>
        </xsl:template>

        <!-- Only the fourth level identifies a language. A third level may be a qualifier (doi, uri, iso). -->
        <xsl:template name="literal" version="2.0">
                <xsl:if test="ancestor::doc:element[4]">
                        <xsl:variable name="lang" select="translate(normalize-space(../@name), '_', '-')"/>
                        <xsl:if test="matches($lang, '^[A-Za-z]{2,3}(-[A-Za-z0-9]{1,8})*$')">
                                <xsl:attribute name="xml:lang" select="$lang"/>
                        </xsl:if>
                </xsl:if>
                <xsl:value-of select="."/>
        </xsl:template>
</xsl:stylesheet>
