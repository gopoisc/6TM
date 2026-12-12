#!/usr/bin/env python3
"""Fabrique res/sixtm/report_template.zip : le modèle Word neutre du rapport 6TM.

Tout est écrit ici, sans partir d'un document existant. Les identifiants de styles
(Titre1, TM1, Grilledutableau…) sont ceux qu'attend ReportGen.java.
Usage : python3 tools/make_report_template.py [sortie.zip]
"""
import sys, zipfile

W = 'xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"'
FONT = "Calibri"
INK, ACCENT, ACCENT2, RULE = "1F2933", "1F4E79", "2E6DA4", "BFC7D1"

def style_p(sid, name, ppr="", rpr="", based="Normal", nxt="Normal", extra=""):
    return (f'<w:style w:type="paragraph" w:customStyle="0" w:styleId="{sid}"><w:name w:val="{name}"/>'
            f'<w:basedOn w:val="{based}"/><w:next w:val="{nxt}"/>{extra}<w:qFormat/>'
            f'<w:pPr>{ppr}</w:pPr><w:rPr>{rpr}</w:rPr></w:style>')

def heading(n, size, before, after, color, border=False):
    b = f'<w:pBdr><w:bottom w:val="single" w:sz="6" w:space="4" w:color="{RULE}"/></w:pBdr>' if border else ""
    return style_p(f"Titre{n}", f"heading {n}",
        f'<w:keepNext/><w:keepLines/>{b}<w:spacing w:before="{before}" w:after="{after}"/><w:outlineLvl w:val="{n-1}"/>',
        f'<w:b/><w:color w:val="{color}"/><w:sz w:val="{size}"/><w:szCs w:val="{size}"/>', extra='<w:uiPriority w:val="9"/>')

def toc(n):
    return style_p(f"TM{n}", f"toc {n}", f'<w:spacing w:after="60"/><w:ind w:left="{(n-1)*240}"/>',
                   '<w:b/>' if n == 1 else "", extra='<w:uiPriority w:val="39"/><w:unhideWhenUsed/>')

styles = f'''<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:styles {W}>
<w:docDefaults><w:rPrDefault><w:rPr><w:rFonts w:ascii="{FONT}" w:hAnsi="{FONT}" w:eastAsia="{FONT}" w:cs="{FONT}"/><w:color w:val="{INK}"/><w:sz w:val="21"/><w:szCs w:val="21"/><w:lang w:val="fr-FR" w:eastAsia="en-US" w:bidi="ar-SA"/></w:rPr></w:rPrDefault>
<w:pPrDefault><w:pPr><w:spacing w:after="120" w:line="264" w:lineRule="auto"/></w:pPr></w:pPrDefault></w:docDefaults>
<w:style w:type="paragraph" w:default="1" w:styleId="Normal"><w:name w:val="Normal"/><w:qFormat/></w:style>
<w:style w:type="character" w:default="1" w:styleId="Policepardfaut"><w:name w:val="Default Paragraph Font"/><w:uiPriority w:val="1"/><w:semiHidden/><w:unhideWhenUsed/></w:style>
<w:style w:type="table" w:default="1" w:styleId="TableauNormal"><w:name w:val="Normal Table"/><w:uiPriority w:val="99"/><w:semiHidden/><w:unhideWhenUsed/><w:tblPr><w:tblInd w:w="0" w:type="dxa"/><w:tblCellMar><w:top w:w="0" w:type="dxa"/><w:left w:w="108" w:type="dxa"/><w:bottom w:w="0" w:type="dxa"/><w:right w:w="108" w:type="dxa"/></w:tblCellMar></w:tblPr></w:style>
<w:style w:type="numbering" w:default="1" w:styleId="Aucuneliste"><w:name w:val="No List"/><w:uiPriority w:val="99"/><w:semiHidden/><w:unhideWhenUsed/></w:style>
{heading(1, 32, 480, 160, ACCENT, True)}
{heading(2, 26, 320, 120, ACCENT2)}
{heading(3, 23, 240, 80, INK)}
{heading(4, 21, 200, 60, INK)}
{style_p("Titre", "Title", '<w:spacing w:before="0" w:after="240"/>', f'<w:b/><w:color w:val="{ACCENT}"/><w:sz w:val="56"/><w:szCs w:val="56"/>')}
{style_p("Sous-titre", "Subtitle", '<w:spacing w:after="160"/>', f'<w:color w:val="{ACCENT2}"/><w:sz w:val="30"/><w:szCs w:val="30"/>')}
{style_p("En-ttedetabledesmatires", "TOC Heading", '<w:keepNext/><w:spacing w:before="240" w:after="200"/>', f'<w:b/><w:color w:val="{ACCENT}"/><w:sz w:val="32"/><w:szCs w:val="32"/>', extra='<w:uiPriority w:val="39"/><w:unhideWhenUsed/>')}
{toc(1)}{toc(2)}{toc(3)}
{style_p("Lgende", "caption", '<w:spacing w:before="60" w:after="200"/><w:jc w:val="center"/>', '<w:i/><w:color w:val="5A6673"/><w:sz w:val="18"/><w:szCs w:val="18"/>', extra='<w:uiPriority w:val="35"/><w:unhideWhenUsed/>')}
{style_p("En-tte", "header", '<w:tabs><w:tab w:val="center" w:pos="4536"/><w:tab w:val="right" w:pos="9072"/></w:tabs><w:spacing w:after="0"/>', '<w:color w:val="5A6673"/><w:sz w:val="18"/><w:szCs w:val="18"/>', extra='<w:uiPriority w:val="99"/><w:unhideWhenUsed/>')}
{style_p("Pieddepage", "footer", '<w:tabs><w:tab w:val="center" w:pos="4536"/><w:tab w:val="right" w:pos="9072"/></w:tabs><w:spacing w:after="0"/>', '<w:color w:val="5A6673"/><w:sz w:val="18"/><w:szCs w:val="18"/>', extra='<w:uiPriority w:val="99"/><w:unhideWhenUsed/>')}
<w:style w:type="table" w:styleId="Grilledutableau"><w:name w:val="Table Grid"/><w:basedOn w:val="TableauNormal"/><w:uiPriority w:val="39"/><w:pPr><w:spacing w:before="40" w:after="40" w:line="240" w:lineRule="auto"/></w:pPr><w:rPr><w:sz w:val="19"/><w:szCs w:val="19"/></w:rPr><w:tblPr><w:tblBorders><w:top w:val="single" w:sz="4" w:space="0" w:color="{RULE}"/><w:left w:val="single" w:sz="4" w:space="0" w:color="{RULE}"/><w:bottom w:val="single" w:sz="4" w:space="0" w:color="{RULE}"/><w:right w:val="single" w:sz="4" w:space="0" w:color="{RULE}"/><w:insideH w:val="single" w:sz="4" w:space="0" w:color="{RULE}"/><w:insideV w:val="single" w:sz="4" w:space="0" w:color="{RULE}"/></w:tblBorders><w:tblCellMar><w:top w:w="40" w:type="dxa"/><w:left w:w="100" w:type="dxa"/><w:bottom w:w="40" w:type="dxa"/><w:right w:w="100" w:type="dxa"/></w:tblCellMar></w:tblPr></w:style>
<w:style w:type="character" w:styleId="Lienhypertexte"><w:name w:val="Hyperlink"/><w:basedOn w:val="Policepardfaut"/><w:uiPriority w:val="99"/><w:unhideWhenUsed/><w:rPr><w:color w:val="{ACCENT2}"/><w:u w:val="single"/></w:rPr></w:style>
</w:styles>'''

settings = f'''<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:settings {W}><w:zoom w:percent="100"/><w:updateFields w:val="true"/><w:defaultTabStop w:val="708"/><w:hyphenationZone w:val="425"/><w:characterSpacingControl w:val="doNotCompress"/><w:compat><w:compatSetting w:name="compatibilityMode" w:uri="http://schemas.microsoft.com/office/word" w:val="15"/></w:compat><w:themeFontLang w:val="fr-FR"/><w:decimalSymbol w:val=","/><w:listSeparator w:val=";"/></w:settings>'''

def para(inner, style):
    return f'<w:p><w:pPr><w:pStyle w:val="{style}"/></w:pPr>{inner}</w:p>'

def run(t):
    return f'<w:r><w:t xml:space="preserve">{t}</w:t></w:r>'

header = f'''<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:hdr {W}>{para(run("{{SYS}}") + '<w:r><w:tab/></w:r><w:r><w:tab/></w:r>' + run("{{TITLE}}"), "En-tte")}</w:hdr>'''

footer = f'''<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:ftr {W}>{para('<w:r><w:tab/></w:r>' + run("Page ") + '<w:r><w:fldChar w:fldCharType="begin"/></w:r><w:r><w:instrText xml:space="preserve"> PAGE </w:instrText></w:r><w:r><w:fldChar w:fldCharType="separate"/></w:r><w:r><w:t>1</w:t></w:r><w:r><w:fldChar w:fldCharType="end"/></w:r>' + run(" / ") + '<w:r><w:fldChar w:fldCharType="begin"/></w:r><w:r><w:instrText xml:space="preserve"> NUMPAGES </w:instrText></w:r><w:r><w:fldChar w:fldCharType="separate"/></w:r><w:r><w:t>1</w:t></w:r><w:r><w:fldChar w:fldCharType="end"/></w:r>', "Pieddepage")}</w:ftr>'''

core = '''<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<cp:coreProperties xmlns:cp="http://schemas.openxmlformats.org/package/2006/metadata/core-properties" xmlns:dc="http://purl.org/dc/elements/1.1/" xmlns:dcterms="http://purl.org/dc/terms/" xmlns:dcmitype="http://purl.org/dc/dcmitype/" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"><dc:title>{{SYS}} – {{TITLE}}</dc:title><dc:creator>{{AUTHOR}}</dc:creator><cp:lastModifiedBy>{{AUTHOR}}</cp:lastModifiedBy><cp:revision>1</cp:revision><dcterms:created xsi:type="dcterms:W3CDTF">{{DATE}}</dcterms:created><dcterms:modified xsi:type="dcterms:W3CDTF">{{DATE}}</dcterms:modified></cp:coreProperties>'''

app = '''<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Properties xmlns="http://schemas.openxmlformats.org/officeDocument/2006/extended-properties" xmlns:vt="http://schemas.openxmlformats.org/officeDocument/2006/docPropsVTypes"><Application>6TM</Application></Properties>'''

rels = '''<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/><Relationship Id="rId2" Type="http://schemas.openxmlformats.org/package/2006/relationships/metadata/core-properties" Target="docProps/core.xml"/><Relationship Id="rId3" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/extended-properties" Target="docProps/app.xml"/></Relationships>'''

parts = {
    "_rels/.rels": rels,
    "word/styles.xml": styles,
    "word/settings.xml": settings,
    "word/header1.xml": header,
    "word/footer1.xml": footer,
    "docProps/core.xml": core,
    "docProps/app.xml": app,
}

out = sys.argv[1] if len(sys.argv) > 1 else "res/sixtm/report_template.zip"
with zipfile.ZipFile(out, "w", zipfile.ZIP_DEFLATED) as z:
    for k, v in parts.items():
        z.writestr(k, v.replace("\n", "") if k != "word/styles.xml" else v)
print("écrit :", out)
