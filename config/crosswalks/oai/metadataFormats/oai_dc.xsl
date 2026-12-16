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
                        <xsl:variable name="values" as="element()*">
                        <!-- dc.title -->
                        <xsl:for-each select="doc:metadata/doc:element[@name='dc']/doc:element[@name='title']/doc:element/doc:field[@name='value']">
                                <dc:title><xsl:call-template name="literal"/></dc:title>
                        </xsl:for-each>
                        <!-- dc.title.* -->
                        <xsl:for-each select="doc:metadata/doc:element[@name='dc']/doc:element[@name='title']/doc:element/doc:element/doc:field[@name='value']">
                                <dc:title><xsl:call-template name="literal"/></dc:title>
                        </xsl:for-each>
                        <!-- dc.creator -->
                        <xsl:for-each select="doc:metadata/doc:element[@name='dc']/doc:element[@name='creator']/doc:element/doc:field[@name='value']">
                                <dc:creator><xsl:call-template name="literal"/></dc:creator>
                        </xsl:for-each>
                        <!-- dc.contributor.author -->
                        <xsl:for-each select="doc:metadata/doc:element[@name='dc']/doc:element[@name='contributor']/doc:element[@name='author']/doc:element/doc:field[@name='value']">
                                <dc:creator><xsl:call-template name="literal"/></dc:creator>
                        </xsl:for-each>


                        <!-- dc.contributor.author -->
                        <xsl:for-each select="doc:metadata/doc:element[@name='dc']/doc:element[@name='contributor']/doc:element[@name='author']/doc:field[@name='value']">
                                <dc:creator><xsl:call-template name="literal"/></dc:creator>
                        </xsl:for-each>

                        <!-- dc.contributor.* (!author) -->
                        <xsl:for-each select="doc:metadata/doc:element[@name='dc']/doc:element[@name='contributor']/doc:element[@name!='author' and
                                                                                                                                @name!='authorID' and
                                                                                                                                @name!='authorLattes' and
                                                                                                                                @name!='advisor1ID' and
                                                                                                                                @name!='advisor1Lattes' and
                                                                                                                                @name!='advisor2ID' and
                                                                                                                                @name!='advisor2Lattes' and
                                                                                                                                @name!='advisor-co1ID' and
                                                                                                                                @name!='advisor-co1Lattes' and
                                                                                                                                @name!='advisor-co2ID' and
                                                                                                                                @name!='advisor-co2Lattes' and
                                                                                                                                @name!='referee1ID' and
                                                                                                                                @name!='referee1Lattes' and
                                                                                                                                @name!='referee2ID' and
                                                                                                                                @name!='referee2Lattes' and
                                                                                                                                @name!='referee3ID' and
                                                                                                                                @name!='referee3Lattes' and
                                                                                                                                @name!='referee4ID' and
                                                                                                                                @name!='referee4Lattes' and
                                                                                                                                @name!='referee5ID' and
                                                                                                                                @name!='referee5Lattes']/doc:element/doc:field[@name='value']">
                                <dc:contributor><xsl:call-template name="literal"/></dc:contributor>
                        </xsl:for-each>

                        <!-- dc.contributor -->
                        <xsl:for-each select="doc:metadata/doc:element[@name='dc']/doc:element[@name='contributor']/doc:element[@name!='author' and
                                                                                                                                @name!='authorID' and
                                                                                                                                @name!='authorLattes' and
                                                                                                                                @name!='advisor1ID' and
                                                                                                                                @name!='advisor1Lattes' and
                                                                                                                                @name!='advisor2ID' and
                                                                                                                                @name!='advisor2Lattes' and
                                                                                                                                @name!='advisor-co1ID' and
                                                                                                                                @name!='advisor-co1Lattes' and
                                                                                                                                @name!='advisor-co2ID' and
                                                                                                                                @name!='advisor-co2Lattes' and
                                                                                                                                @name!='referee1ID' and
                                                                                                                                @name!='referee1Lattes' and
                                                                                                                                @name!='referee2ID' and
                                                                                                                                @name!='referee2Lattes' and
                                                                                                                                @name!='referee3ID' and
                                                                                                                                @name!='referee3Lattes' and
                                                                                                                                @name!='referee4ID' and
                                                                                                                                @name!='referee4Lattes' and
                                                                                                                                @name!='referee5ID' and
                                                                                                                                @name!='referee5Lattes']/doc:field[@name='value']">
                                <dc:contributor><xsl:call-template name="literal"/></dc:contributor>
                        </xsl:for-each>

                        <!-- dc.subject -->
                        <xsl:for-each select="doc:metadata/doc:element[@name='dc']/doc:element[@name='subject']/doc:element/doc:field[@name='value']">
                                <dc:subject><xsl:call-template name="literal"/></dc:subject>
                        </xsl:for-each>
                        <!-- dc.subject.* -->
                        <xsl:for-each select="doc:metadata/doc:element[@name='dc']/doc:element[@name='subject']/doc:element/doc:element/doc:field[@name='value']">
                                <dc:subject><xsl:call-template name="literal"/></dc:subject>
                        </xsl:for-each>
                        <!-- dc.description -->
                        <xsl:for-each select="doc:metadata/doc:element[@name='dc']/doc:element[@name='description']/doc:element/doc:field[@name='value']">
                                <dc:description><xsl:call-template name="literal"/></dc:description>
                        </xsl:for-each>
                        <!-- dc.description.* (not provenance)-->
                        <xsl:for-each select="doc:metadata/doc:element[@name='dc']/doc:element[@name='description']/doc:element[@name!='provenance']/doc:element/doc:field[@name='value']">
                                <dc:description><xsl:call-template name="literal"/></dc:description>
                        </xsl:for-each>
                        <!-- dc.date -->
                        <xsl:for-each select="doc:metadata/doc:element[@name='dc']/doc:element[@name='date']/doc:element/doc:field[@name='value']">
                                <dc:date><xsl:call-template name="literal"/></dc:date>
                        </xsl:for-each>
                        <!-- dc.date.* -->
                        <xsl:for-each select="doc:metadata/doc:element[@name='dc']/doc:element[@name='date']/doc:element/doc:element/doc:field[@name='value']">
                                <dc:date><xsl:call-template name="literal"/></dc:date>
                        </xsl:for-each>
                        <!-- dc.type -->
                        <xsl:for-each select="doc:metadata/doc:element[@name='dc']/doc:element[@name='type']/doc:element/doc:field[@name='value']">
                                <dc:type><xsl:call-template name="literal"/></dc:type>
                        </xsl:for-each>
                        <!-- dc.type.* -->
                        <xsl:for-each select="doc:metadata/doc:element[@name='dc']/doc:element[@name='type']/doc:element/doc:element/doc:field[@name='value']">
                                <dc:type><xsl:call-template name="literal"/></dc:type>
                        </xsl:for-each>
                        <!-- dc.identifier -->
                        <xsl:for-each select="doc:metadata/doc:element[@name='dc']/doc:element[@name='identifier']/doc:element/doc:field[@name='value']">
                                <dc:identifier><xsl:call-template name="literal"/></dc:identifier>
                        </xsl:for-each>
                        <!-- dc.identifier.* -->
                        <xsl:for-each select="doc:metadata/doc:element[@name='dc']/doc:element[@name='identifier']/doc:element/doc:element/doc:field[@name='value']">
                                <dc:identifier><xsl:call-template name="literal"/></dc:identifier>
                        </xsl:for-each>
                        <!-- dc.language -->
                        <xsl:for-each select="doc:metadata/doc:element[@name='dc']/doc:element[@name='language']/doc:element/doc:field[@name='value']">
                                <dc:language><xsl:call-template name="literal"/></dc:language>
                        </xsl:for-each>
                        <!-- dc.language.* -->
                        <xsl:for-each select="doc:metadata/doc:element[@name='dc']/doc:element[@name='language']/doc:element/doc:element/doc:field[@name='value']">
                                <dc:language><xsl:call-template name="literal"/></dc:language>
                        </xsl:for-each>
                        <!-- dc.relation -->
                        <xsl:for-each select="doc:metadata/doc:element[@name='dc']/doc:element[@name='relation']/doc:element/doc:field[@name='value']">
                                <dc:relation><xsl:call-template name="literal"/></dc:relation>
                        </xsl:for-each>
                        <!-- dc.relation.* -->
                        <xsl:for-each select="doc:metadata/doc:element[@name='dc']/doc:element[@name='relation']/doc:element/doc:element/doc:field[@name='value']">
                                <dc:relation><xsl:call-template name="literal"/></dc:relation>
                        </xsl:for-each>
                        <!-- dc.rights -->
                        <xsl:for-each select="doc:metadata/doc:element[@name='dc']/doc:element[@name='rights']/doc:element/doc:field[@name='value']">
                                <dc:rights><xsl:call-template name="literal"/></dc:rights>
                        </xsl:for-each>
                        <!-- dc.rights.* -->
                        <xsl:for-each select="doc:metadata/doc:element[@name='dc']/doc:element[@name='rights']/doc:element/doc:element/doc:field[@name='value']">
                                <dc:rights><xsl:call-template name="literal"/></dc:rights>
                        </xsl:for-each>
                        <!-- dc.format -->
                        <xsl:for-each select="doc:metadata/doc:element[@name='dc']/doc:element[@name='format']/doc:element/doc:field[@name='value']">
                                <dc:format><xsl:call-template name="literal"/></dc:format>
                        </xsl:for-each>
                        <!-- dc.format.* -->
                        <xsl:for-each select="doc:metadata/doc:element[@name='dc']/doc:element[@name='format']/doc:element/doc:element/doc:field[@name='value']">
                                <dc:format><xsl:call-template name="literal"/></dc:format>
                        </xsl:for-each>
                        <!-- ? -->
                        <xsl:for-each select="doc:metadata/doc:element[@name='bitstreams']/doc:element[@name='bitstream']/doc:field[@name='format']">
                                <dc:format><xsl:call-template name="literal"/></dc:format>
                        </xsl:for-each>
                        <!-- dc.coverage -->
                        <xsl:for-each select="doc:metadata/doc:element[@name='dc']/doc:element[@name='coverage']/doc:element/doc:field[@name='value']">
                                <dc:coverage><xsl:call-template name="literal"/></dc:coverage>
                        </xsl:for-each>
                        <!-- dc.coverage.* -->
                        <xsl:for-each select="doc:metadata/doc:element[@name='dc']/doc:element[@name='coverage']/doc:element/doc:element/doc:field[@name='value']">
                                <dc:coverage><xsl:call-template name="literal"/></dc:coverage>
                        </xsl:for-each>
                        <!-- dc.publisher -->
                        <xsl:for-each select="doc:metadata/doc:element[@name='dc']/doc:element[@name='publisher']/doc:element/doc:field[@name='value']">
                                <dc:publisher><xsl:call-template name="literal"/></dc:publisher>
                        </xsl:for-each>
                        <!-- dc.publisher.* -->
                        <xsl:for-each select="doc:metadata/doc:element[@name='dc']/doc:element[@name='publisher']/doc:element/doc:element/doc:field[@name='value']">
                                <dc:publisher><xsl:call-template name="literal"/></dc:publisher>
                        </xsl:for-each>

                        <!-- dc.source -->
                        <xsl:for-each select="doc:metadata/doc:element[@name='dc']/doc:element[@name='source']/doc:element/doc:field[@name='value']">
                                <dc:source><xsl:call-template name="literal"/></dc:source>
                        </xsl:for-each>

                        <!-- dc.source.* -->
			<xsl:for-each select="doc:metadata/doc:element[@name='dc']/doc:element[@name='source']/doc:element/doc:element/doc:field[@name='value']">
                                <dc:source><xsl:call-template name="literal"/></dc:source>
                        </xsl:for-each>

                        </xsl:variable>
                        <!-- Qualifiers collapse in simple DC. Keep the first occurrence of each term, language and literal. -->
                        <xsl:for-each-group version="2.0" select="$values" group-by="concat(local-name(), '|', lower-case(@xml:lang), '|', string(.))">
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

        <!-- DSpace encodes the language in the parent element. The "none" sentinel is not a language. -->
        <xsl:template name="literal">
                <xsl:variable name="lang" select="replace(normalize-space(../@name), '_', '-')"/>
                <xsl:if test="ancestor::doc:element[@name='dc'] and matches($lang, '^[a-z]{2,3}(-[a-zA-Z0-9]{1,8})*$', 'i')">
                        <xsl:attribute name="xml:lang" select="$lang"/>
                </xsl:if>
                <xsl:value-of select="."/>
        </xsl:template>
</xsl:stylesheet>
