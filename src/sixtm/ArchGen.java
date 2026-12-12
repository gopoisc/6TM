package sixtm;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Génération de l'architecture (sous-systèmes, ports, connecteurs, IBD) et de
 * l'architecture fonctionnelle (activités avec couloirs, allocations) à partir
 * des sections « architecture » et « fonctions » de la spécification JSON.
 * Travaille sur l'état d'un CdcGen (mêmes éléments, mêmes diagrammes).
 */
final class ArchGen {
    static final String FEAT = CdcGen.FEAT_SYS;
    static final String SYSML_IBD = "SysML Internal Block Diagram";
    static final String SYSML_ACT = "SysML Activity Diagram";
    static final String SYSML_BDD = "SysML Block Definition Diagram";

    final CdcGen g;
    final String modelId;
    String pkgArch, pkgLog, pkgFct, pkgFe, pkgAlloc;

    // composants
    final Map<String, String> comp = new LinkedHashMap<>();          // nom normalisé -> id bloc
    final Map<String, String> partOf = new HashMap<>();              // id bloc -> id part (dans le système)
    final Map<String, Map<String, String>> ports = new HashMap<>();  // id bloc -> (nom port normalisé -> id port)
    final Map<String, String> portName = new HashMap<>();
    final Map<String, String> portFlow = new HashMap<>();
    final Map<String, String> portDir = new HashMap<>();
    final List<String[]> conns = new ArrayList<>();      // id connecteur, bloc A, port A, bloc B, port B, flux, endA, endB
    final List<String[]> ctxConns = new ArrayList<>();   // connexions avec l'extérieur : idConn, ext, portExt, portSys, flux, endSys, endExt
    final Map<String, String> sysPortOfExt = new LinkedHashMap<>();
    String ctxId, ctxSysPart;
    final Map<String, String> ctxPartOf = new HashMap<>();
    final Map<String, String> fnOf = new HashMap<>();    // nom fonction élémentaire normalisé -> id activité
    final List<String[]> allocs = new ArrayList<>();     // fonction, bloc, id abstraction
    final Map<String, String> bomId = new HashMap<>();   // id bloc -> id association composition
    final Map<String, String> bomEnd = new HashMap<>();  // id bloc -> id extrémité côté système

    ArchGen(CdcGen g, String modelId) {
        this.g = g;
        this.modelId = modelId;
    }

    static String norm(String s) { return CdcGen.norm(s); }
    static String cap(String s) { return CdcGen.cap(s); }
    static String esc(String s) { return RhpConvert.esc(s); }

    RhpConvert.E pkg(String owner, String name) {
        String id = g.id("pkg");
        return g.put(owner, new RhpConvert.E("packagedElement", "xmi:type", "uml:Package", "xmi:id", id, "name", name));
    }

    boolean hasContent() {
        return !Json.list(Json.map(g.S, "architecture"), "composants").isEmpty() || !Json.list(g.S, "fonctions").isEmpty();
    }

    void run() {
        if (!hasContent()) return;
        pkgArch = pkg(modelId, "Définir l'architecture du système").id();
        pkgLog = pkg(pkgArch, "Architecture logique").id();
        pkgFct = pkg(pkgArch, "Architecture fonctionnelle").id();
        pkgFe = pkg(pkgFct, "Fonctions élémentaires").id();
        pkgAlloc = pkg(pkgArch, "Allocations").id();
        buildComponents();
        buildLinks();
        buildFunctions();
        diagramBdd();
        diagramIbd();
        diagramContext();
        if (!allocs.isEmpty()) matrix("Matrice d'allocation fonctions / sous-systèmes", "Allocate", pkgFe, pkgLog,
            "http://www.omg.org/spec/UML/20131001/UML.xmi#Activity", "SysML Profile.mdzip#" + BLOCK_ST);
        if (!comp.isEmpty() && g.PKG_REQ != null) matrix("Matrice de satisfaction sous-systèmes / exigences", "Satisfy", pkgLog, g.PKG_REQ,
            "SysML Profile.mdzip#" + BLOCK_ST, "SysML Profile.mdzip#" + RhpConvert.SYS.get("Requirement"));
    }

    static final String BLOCK_ST = "_11_5EAPbeta_be00301_1147424179914_458922_958";

    /** Matrice de dépendances native Cameo (lignes = rowScope, colonnes = colScope, critère = stéréotype de relation). */
    void matrix(String name, String kind, String rowScope, String colScope, String rowType, String colType) {
        String id = g.id("mx"), ap = g.id("ma");
        String dia = "<ownedDiagram xmi:type='uml:Diagram' xmi:id='" + id + "' name='" + esc(name) + "' visibility='public' ownerOfDiagram='" + pkgAlloc
            + "'>\n\t<xmi:Extension extender='MagicDraw UML 19.0'>\n\t\t<diagramRepresentation>\n\t\t\t<diagram:DiagramRepresentationObject ID='" + g.id("mr")
            + "' initialFrameSizeSet='true' requiredFeature='DependencyMatrixPlugin#Dependency Matrix;UML_Standard_Profile.mdzip' type='Dependency Matrix' umlType='Class Diagram' xmi:id='"
            + g.id("dr") + "' xmi:version='2.0' xmlns:binary='http://www.nomagic.com/ns/cameo/client/binary/1.0' xmlns:diagram='http://www.nomagic.com/ns/magicdraw/core/diagram/1.0' xmlns:xmi='http://www.omg.org/XMI' xmlns:xsi='http://www.w3.org/2001/XMLSchema-instance'>\n\t\t\t\t<diagramContents xmi:id='"
            + g.id("dc") + "'>\n\t\t\t\t\t<binaryObject xmi:id='" + g.id("bo") + "' xsi:type='binary:StreamIdentityBinaryObject'/>\n\t\t\t\t</diagramContents>\n\t\t\t</diagram:DiagramRepresentationObject>\n\t\t</diagramRepresentation>\n\t</xmi:Extension>\n</ownedDiagram>";
        g.diaOf.computeIfAbsent(pkgAlloc, k -> new ArrayList<>()).add(dia);
        String crit = esc(String.format("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n<callExpressionSpecification xmlns=\"http://www.nomagic.com/schemas/MagicDraw/StructuredExpression/2013\">\n    <taggedValues>\n        <entry key=\"name\">\n            <value>%s</value>\n        </entry>\n    </taggedValues>\n    <argument xsi:type=\"lookupExpressionSpecification\" symbol=\"THIS\" xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\"/>\n    <expression xsi:type=\"dslRelationExpressionSpecification\" stereotype=\"%s\" includeSubtypes=\"true\" direction=\"DIRECT\" xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\"/>\n</callExpressionSpecification>\n",
            kind, RhpConvert.SYS.get(kind)));
        g.apps.add("\t<Dependency_Matrix_Profile:DependencyMatrix xmi:id='" + ap + "' base_Diagram='" + id
            + "' columnTextDirection='Vertical' columnOwnerDisplayMode='Compact tree' showInnerDependencies='true' showElements='All' columnHeaderHeight='220' rowHeaderWidth='330' rowOwnerDisplayMode='Compact tree' direction='Row to column' suppressCriteriaArea='false' hideTypes='false' hideScope='false' hideDependencyCriteria='false' rowSortingMode='Ascending' columnSortingMode='Ascending' readOnly='false' takeWholeModelAsScope='false' legendLocation='Top-Left Corner'>\n\t\t<dependencyCriteria>"
            + crit + "</dependencyCriteria>\n\t</Dependency_Matrix_Profile:DependencyMatrix>\n\t<Dependency_Matrix_Profile:MatrixFilter xmi:id='" + ap + "_f' base_Diagram='" + id
            + "' rowTypesIncludeSubtypes='true' columnTypesIncludeSubtypes='true' columnScopeDefined='true' rowScopeDefined='true' rowScope='" + rowScope + "' columnScope='" + colScope
            + "'>\n\t\t<rowElementType href='" + rowType + "'/>\n\t\t<columnElementType href='" + colType + "'/>\n\t</Dependency_Matrix_Profile:MatrixFilter>\n\t<MagicDraw_Profile:DiagramInfo xmi:id='"
            + ap + "_i' base_Diagram='" + id + "' Author='6TM' Last_modified_by='6TM'/>");
        g.stat("matrices");
    }

    // ------------------------------------------------------------------ modèle

    String compByName(String name) {
        String n = norm(name);
        if (n.isEmpty()) return null;
        if (comp.containsKey(n)) return comp.get(n);
        for (Map.Entry<String, String> e : comp.entrySet())
            if (e.getKey().contains(n) || n.contains(e.getKey())) return e.getValue();
        return null;
    }

    String extByName(String name) {
        String n = norm(name);
        if (n.isEmpty()) return null;
        if (g.ext.containsKey(n)) return g.ext.get(n);
        for (Map.Entry<String, String> e : g.ext.entrySet())
            if (e.getKey().contains(n) || n.contains(e.getKey())) return e.getValue();
        return null;
    }

    static String lower(String s) {
        if (s == null || s.isEmpty()) return s;
        if (s.length() > 1 && Character.isUpperCase(s.charAt(1))) return s;
        return Character.toLowerCase(s.charAt(0)) + s.substring(1);
    }

    void buildComponents() {
        RhpConvert.E sys = g.el.get(g.sysId);
        for (Object c : Json.list(Json.map(g.S, "architecture"), "composants")) {
            String nom = cap(Json.str(c, "nom"));
            if (nom.isEmpty() || comp.containsKey(norm(nom))) continue;
            String id = g.id("ss");
            RhpConvert.E e = g.put(pkgLog, new RhpConvert.E("packagedElement", "xmi:type", "uml:Class", "xmi:id", id, "name", nom));
            g.doc(e, Json.str(c, "description"));
            g.sysml("Block", "base_Class", id);
            g.ie("Sous-système", "base_Element", id);
            comp.put(norm(nom), id);
            g.stat("sous-systèmes");
            // part dans le système + association de composition
            String part = g.id("part"), as = g.id("as"), end = g.id("ae");
            sys.add(new RhpConvert.E("ownedAttribute", "xmi:type", "uml:Property", "xmi:id", part, "name", lower(nom),
                "visibility", "public", "aggregation", "composite", "type", id, "association", as));
            RhpConvert.E a = g.put(pkgLog, new RhpConvert.E("packagedElement", "xmi:type", "uml:Association", "xmi:id", as));
            a.add(new RhpConvert.E("memberEnd", "xmi:idref", part));
            a.add(new RhpConvert.E("memberEnd", "xmi:idref", end));
            g.el.put(end, a.add(new RhpConvert.E("ownedEnd", "xmi:type", "uml:Property", "xmi:id", end, "visibility", "public", "type", g.sysId, "association", as)));
            g.nameOf.put(part, lower(nom));
            partOf.put(id, part);
            bomId.put(id, as);
            bomEnd.put(id, end);
            for (Object p : Json.list(c, "ports")) addPort(id, Json.str(p, "nom"), Json.str(p, "flux"), Json.str(p, "direction"));
            for (String r : Json.strs(c, "exigences")) {
                String rq = g.reqRef(r);
                if (rq != null) g.abstraction(pkgAlloc, id, rq, "Satisfy");
            }
        }
    }

    String addPort(String block, String name, String flux, String dir) {
        name = name == null ? "" : name.strip();
        if (name.isEmpty()) name = "p_" + (flux == null || flux.isBlank() ? "" + (ports.getOrDefault(block, Map.of()).size() + 1) : lower(flux).replaceAll("\\s+", "_"));
        Map<String, String> pm = ports.computeIfAbsent(block, k -> new LinkedHashMap<>());
        if (pm.containsKey(norm(name))) return pm.get(norm(name));
        String id = g.id("port");
        RhpConvert.E b = g.el.get(block);
        b.add(new RhpConvert.E("ownedAttribute", "xmi:type", "uml:Port", "xmi:id", id, "name", name, "visibility", "public", "aggregation", "composite"));
        g.sysml("ProxyPort", "base_Port", id);
        g.nameOf.put(id, name);
        pm.put(norm(name), id);
        portName.put(id, name);
        portFlow.put(id, flux == null ? "" : flux);
        portDir.put(id, dir == null ? "" : norm(dir));
        g.stat("ports");
        return id;
    }

    String findPort(String block, String name, String flux, String dir) {
        Map<String, String> pm = ports.getOrDefault(block, Map.of());
        if (name != null && !name.isBlank()) {
            String p = pm.get(norm(name));
            if (p != null) return p;
        }
        if (flux != null && !flux.isBlank()) {
            for (String p : pm.values()) if (norm(portFlow.get(p)).equals(norm(flux))) return p;
        }
        return addPort(block, name, flux, dir);
    }

    String connector(String owner, String partA, String portA, String partB, String portB, String flux, String[] endsOut) {
        String id = g.id("cn"), ea = g.id("ce"), eb = g.id("ce");
        RhpConvert.E o = g.el.get(owner);
        RhpConvert.E c = o.add(new RhpConvert.E("ownedConnector", "xmi:type", "uml:Connector", "xmi:id", id,
            "name", flux == null || flux.isBlank() ? null : flux, "visibility", "public"));
        c.add(new RhpConvert.E("end", "xmi:type", "uml:ConnectorEnd", "xmi:id", ea, "partWithPort", partA, "role", portA));
        c.add(new RhpConvert.E("end", "xmi:type", "uml:ConnectorEnd", "xmi:id", eb, "partWithPort", partB, "role", portB));
        endsOut[0] = ea;
        endsOut[1] = eb;
        g.stat("connecteurs");
        return id;
    }

    void buildLinks() {
        for (Object l : Json.list(Json.map(g.S, "architecture"), "liaisons")) {
            String de = Json.str(l, "de"), vers = Json.str(l, "vers"), flux = cap(Json.str(l, "flux"));
            String a = compByName(de), b = compByName(vers);
            if (a != null && b != null && !a.equals(b)) {
                String pa = findPort(a, Json.str(l, "port_de"), flux, "sortie");
                String pb = findPort(b, Json.str(l, "port_vers"), flux, "entree");
                String[] ends = new String[2];
                String id = connector(g.sysId, partOf.get(a), pa, partOf.get(b), pb, flux, ends);
                conns.add(new String[]{id, a, pa, b, pb, flux, ends[0], ends[1]});
                continue;
            }
            // échange avec l'extérieur : composant <-> système externe
            String ext = null, c = null, pc = null;
            boolean out = false;
            if (a != null && b == null) { ext = extByName(vers); c = a; pc = Json.str(l, "port_de"); out = true; }
            else if (b != null && a == null) { ext = extByName(de); c = b; pc = Json.str(l, "port_vers"); }
            if (ext == null) continue;
            findPort(c, pc, flux, out ? "sortie" : "entree");
            String en = g.nameOf.getOrDefault(ext, "ext");
            final boolean outF = out;
            String sp = sysPortOfExt.computeIfAbsent(ext, k -> addPort(g.sysId, "p_" + lower(en).replaceAll("\\s+", "_"), flux, outF ? "sortie" : "entree"));
            String ep = addPort(ext, "p_" + lower(g.sys).replaceAll("\\s+", "_"), flux, out ? "entree" : "sortie");
            ctxConns.add(new String[]{null, ext, ep, sp, flux, null, null});
        }
        if (!ctxConns.isEmpty()) {
            ctxId = g.id("ctx");
            RhpConvert.E ctx = g.put(pkgArch, new RhpConvert.E("packagedElement", "xmi:type", "uml:Class", "xmi:id", ctxId, "name", g.sys + " dans son environnement"));
            g.sysml("Block", "base_Class", ctxId);
            ctxSysPart = g.id("part");
            ctx.add(new RhpConvert.E("ownedAttribute", "xmi:type", "uml:Property", "xmi:id", ctxSysPart, "name", lower(g.sys),
                "visibility", "public", "aggregation", "composite", "type", g.sysId));
            g.nameOf.put(ctxSysPart, lower(g.sys));
            LinkedHashSet<String> exts = new LinkedHashSet<>();
            for (String[] c : ctxConns) exts.add(c[1]);
            for (String e : exts) {
                String p = g.id("part");
                ctx.add(new RhpConvert.E("ownedAttribute", "xmi:type", "uml:Property", "xmi:id", p, "name", lower(g.nameOf.getOrDefault(e, "ext")),
                    "visibility", "public", "aggregation", "composite", "type", e));
                ctxPartOf.put(e, p);
            }
            // un connecteur par couple (port système, système externe)
            Map<String, String[]> seen = new LinkedHashMap<>();
            for (String[] c : ctxConns) {
                String k = c[1] + "|" + c[3];
                if (seen.containsKey(k)) {
                    String[] p0 = seen.get(k);
                    if (!norm(p0[4]).contains(norm(c[4]))) p0[4] = p0[4] + " / " + c[4];
                    continue;
                }
                seen.put(k, c);
            }
            for (String[] c : seen.values()) {
                String[] ends = new String[2];
                c[0] = connector(ctxId, ctxSysPart, c[3], ctxPartOf.get(c[1]), c[2], c[4], ends);
                c[5] = ends[0];
                c[6] = ends[1];
            }
            ctxConns.clear();
            ctxConns.addAll(seen.values());
        }
    }

    String function(String name) {
        String n = norm(name);
        if (fnOf.containsKey(n)) return fnOf.get(n);
        String id = g.id("fn");
        g.put(pkgFe, new RhpConvert.E("packagedElement", "xmi:type", "uml:Activity", "xmi:id", id, "name", cap(name)));
        fnOf.put(n, id);
        g.stat("fonctions");
        return id;
    }

    void allocate(String fn, String block) {
        for (String[] a : allocs) if (a[0].equals(fn) && a[1].equals(block)) return;
        String id = g.abstraction(pkgAlloc, fn, block, "Allocate");
        allocs.add(new String[]{fn, block, id});
    }

    // ----------------------------------------------------------- activités

    static final class Step {
        String name, comp, out, cond, sinon;
        String node, fn, pinOut, pinIn, dec, decFinal;
    }

    void buildFunctions() {
        for (Object f : Json.list(g.S, "fonctions")) {
            String nom = cap(Json.str(f, "nom"));
            List<Object> acts = Json.list(f, "actions");
            if (nom.isEmpty() || acts.isEmpty()) continue;
            String aid = g.id("act");
            RhpConvert.E act = g.put(pkgFct, new RhpConvert.E("packagedElement", "xmi:type", "uml:Activity", "xmi:id", aid, "name", nom));
            g.stat("activités");
            String rq = g.reqRef(Json.str(f, "exigence"));
            if (rq == null) for (Map.Entry<String, String> e : g.reqName.entrySet()) if (norm(e.getValue()).equals(norm(nom))) rq = e.getKey();
            if (rq != null) g.abstraction(pkgFct, aid, rq, "Refine");

            List<Step> steps = new ArrayList<>();
            for (Object a : acts) {
                Step s = new Step();
                s.name = cap(Json.str(a, "nom"));
                if (s.name.isEmpty()) continue;
                s.comp = compByName(Json.str(a, "composant"));
                s.out = cap(Json.str(a, "objet_sortie"));
                s.cond = Json.str(a, "condition").strip();
                s.sinon = Json.str(a, "sinon").strip();
                steps.add(s);
            }
            if (steps.isEmpty()) continue;
            // couloirs
            List<String> lanes = new ArrayList<>();
            for (Step s : steps) if (s.comp != null && !lanes.contains(s.comp)) lanes.add(s.comp);
            Map<String, String> partition = new LinkedHashMap<>();
            for (String c : lanes) {
                String pid = g.id("ap");
                partition.put(c, pid);
                act.add(new RhpConvert.E("partition", "xmi:idref", pid));
            }
            Map<String, RhpConvert.E> groups = new LinkedHashMap<>();
            for (String c : lanes) {
                String pid = partition.get(c);
                RhpConvert.E gr = new RhpConvert.E("group", "xmi:type", "uml:ActivityPartition", "xmi:id", pid, "visibility", "public", "represents", partOf.get(c));
                groups.put(c, gr);
                g.sysml("AllocateActivityPartition", "base_ActivityPartition", pid);
            }
            List<RhpConvert.E> nodes = new ArrayList<>(), edges = new ArrayList<>();
            String init = g.id("in");
            nodes.add(node("uml:InitialNode", init, null, steps.get(0).comp, partition, groups));
            for (Step s : steps) {
                s.node = g.id("cba");
                s.fn = function(s.name);
                if (s.comp != null) allocate(s.fn, s.comp);
                RhpConvert.E n = node("uml:CallBehaviorAction", s.node, s.fn, s.comp, partition, groups);
                nodes.add(n);
                g.nameOf.put(s.node, s.name);
            }
            String fin = g.id("fin");
            Step last = steps.get(steps.size() - 1);
            nodes.add(node("uml:ActivityFinalNode", fin, null, last.comp, partition, groups));
            // pins pour les objets transmis
            for (int i = 0; i + 1 < steps.size(); i++) {
                Step s = steps.get(i), t = steps.get(i + 1);
                if (s.out.isEmpty() || !s.cond.isEmpty()) continue;
                s.pinOut = g.id("pin");
                t.pinIn = g.id("pin");
                nodeOf(nodes, s.node).add(new RhpConvert.E("result", "xmi:type", "uml:OutputPin", "xmi:id", s.pinOut, "name", lower(s.out), "visibility", "public"));
                nodeOf(nodes, t.node).add(new RhpConvert.E("argument", "xmi:type", "uml:InputPin", "xmi:id", t.pinIn, "name", lower(s.out), "visibility", "public"));
                g.nameOf.put(s.pinOut, lower(s.out));
                g.nameOf.put(t.pinIn, lower(s.out));
            }
            // flux
            List<String[]> flows = new ArrayList<>(); // id, kind, src, tgt, guard, partitionComp
            flows.add(new String[]{g.id("cf"), "uml:ControlFlow", init, steps.get(0).node, null, steps.get(0).comp});
            for (int i = 0; i < steps.size(); i++) {
                Step s = steps.get(i);
                String next = i + 1 < steps.size() ? steps.get(i + 1).node : fin;
                Step ns = i + 1 < steps.size() ? steps.get(i + 1) : null;
                if (!s.cond.isEmpty()) {
                    s.dec = g.id("dec");
                    nodes.add(node("uml:DecisionNode", s.dec, null, s.comp, partition, groups));
                    flows.add(new String[]{g.id("cf"), "uml:ControlFlow", s.node, s.dec, null, s.comp});
                    flows.add(new String[]{g.id("cf"), "uml:ControlFlow", s.dec, next, s.cond, s.comp});
                    String alt = null;
                    for (Step o : steps) if (o != s && norm(o.name).equals(norm(s.sinon))) alt = o.node;
                    if (alt == null) {
                        s.decFinal = g.id("fin");
                        nodes.add(node("uml:ActivityFinalNode", s.decFinal, null, s.comp, partition, groups));
                        alt = s.decFinal;
                    }
                    flows.add(new String[]{g.id("cf"), "uml:ControlFlow", s.dec, alt, "else", s.comp});
                } else if (s.pinOut != null && ns != null) {
                    flows.add(new String[]{g.id("of"), "uml:ObjectFlow", s.pinOut, ns.pinIn, null, s.comp});
                } else {
                    flows.add(new String[]{g.id("cf"), "uml:ControlFlow", s.node, next, null, s.comp});
                }
            }
            for (String[] f2 : flows) {
                RhpConvert.E e = new RhpConvert.E("edge", "xmi:type", f2[1], "xmi:id", f2[0], "visibility", "public", "source", f2[2], "target", f2[3]);
                if (f2[5] != null && partition.containsKey(f2[5])) {
                    e.add(new RhpConvert.E("inPartition", "xmi:idref", partition.get(f2[5])));
                    groups.get(f2[5]).add(new RhpConvert.E("edge", "xmi:idref", f2[0]));
                }
                if (f2[4] != null) {
                    RhpConvert.E gd = e.add(new RhpConvert.E("guard", "xmi:type", "uml:OpaqueExpression", "xmi:id", g.id("gd")));
                    gd.add(new RhpConvert.E("body").text(f2[4]));
                    gd.add(new RhpConvert.E("language").text("English"));
                }
                e.add(new RhpConvert.E("weight", "xmi:type", "uml:LiteralUnlimitedNatural", "xmi:id", g.id("w"), "value", "1"));
                edges.add(e);
            }
            for (RhpConvert.E e : edges) act.add(e);
            for (RhpConvert.E gr : groups.values()) act.add(gr);
            for (RhpConvert.E n : nodes) act.add(n);
            diagramActivity(nom, aid, steps, lanes, partition, init, fin, flows);
        }
    }

    RhpConvert.E node(String type, String id, String behavior, String comp, Map<String, String> partition, Map<String, RhpConvert.E> groups) {
        RhpConvert.E n = new RhpConvert.E("node", "xmi:type", type, "xmi:id", id, "visibility", "public", "behavior", behavior);
        if (comp != null && partition.containsKey(comp)) {
            n.add(new RhpConvert.E("inPartition", "xmi:idref", partition.get(comp)));
            groups.get(comp).add(new RhpConvert.E("node", "xmi:idref", id));
        }
        g.el.put(id, n);
        return n;
    }

    static RhpConvert.E nodeOf(List<RhpConvert.E> nodes, String id) {
        for (RhpConvert.E n : nodes) if (id.equals(n.id())) return n;
        throw new IllegalStateException(id);
    }

    // ------------------------------------------------------------ vues

    static String geo(double x, double y, double w, double h) { return RhpDiagrams.geo(x, y, w, h); }

    static String pgeo(List<double[]> p) { return RhpDiagrams.pgeo(p); }

    static String ind(String s, String t) { return RhpDiagrams.ind(s, t); }

    String view(CdcGen.D d, String cls, String ref, double x, double y, double w, double h, String extra, List<String> kids) {
        String vid = d.vid();
        if (ref != null) {
            d.use(ref);
            d.view.put(ref, vid);
            d.box.put(ref, new double[]{x, y, w, h});
        }
        StringBuilder b = new StringBuilder("<mdElement elementClass='" + cls + "' xmi:id='" + vid + "'>\n");
        if (ref != null) b.append("\t<elementID xmi:idref='").append(ref).append("'/>\n");
        b.append("\t<geometry>").append(geo(x, y, w, h)).append("</geometry>\n");
        if (extra != null) b.append(extra);
        if (ref != null) b.append("\t<compartment compartmentID='TAGGED_VALUES'/>\n");
        if (kids == null || kids.isEmpty()) b.append("\t<mdOwnedViews/>\n");
        else {
            b.append("\t<mdOwnedViews>\n");
            for (String k : kids) b.append("\t\t").append(ind(k, "\t\t")).append('\n');
            b.append("\t</mdOwnedViews>\n");
        }
        b.append("</mdElement>");
        return vid + "\u0000" + b;
    }

    static String xmlOf(String v) { return v.substring(v.indexOf('\u0000') + 1); }

    static String vidOf(String v) { return v.substring(0, v.indexOf('\u0000')); }

    String textBox(CdcGen.D d, String text, double x, double y) {
        String[] l = d.label("TextBox", text, x, y, null).split("\u0000");
        return l[1];
    }

    String link(CdcGen.D d, String cls, String ref, String firstView, String secondView, List<double[]> pts, String name, double[] namePos, List<String> extraKids) {
        String vid = d.vid();
        if (ref != null) d.use(ref);
        StringBuilder b = new StringBuilder("<mdElement elementClass='" + cls + "' xmi:id='" + vid + "'>\n");
        if (ref != null) b.append("\t<elementID xmi:idref='").append(ref).append("'/>\n");
        b.append("\t<linkFirstEndID xmi:idref='").append(firstView).append("'/>\n");
        b.append("\t<linkSecondEndID xmi:idref='").append(secondView).append("'/>\n");
        b.append("\t<geometry>").append(pgeo(pts)).append("</geometry>\n");
        b.append("\t<compartment compartmentID='TAGGED_VALUES'/>\n");
        List<String> kids = new ArrayList<>();
        if (extraKids != null) kids.addAll(extraKids);
        if (name != null && !name.isBlank()) {
            String[] l = d.label("TextBox", name, namePos[0], namePos[1], null).split("\u0000");
            b.append("\t<linkNameID xmi:idref='").append(l[0]).append("'/>\n");
            kids.add(l[1]);
        }
        b.append("\t<nameVisible xmi:value='true'/>\n");
        if (kids.isEmpty()) b.append("\t<mdOwnedViews/>\n");
        else {
            b.append("\t<mdOwnedViews>\n");
            for (String k : kids) b.append("\t\t").append(ind(k, "\t\t")).append('\n');
            b.append("\t</mdOwnedViews>\n");
        }
        b.append("</mdElement>");
        return b.toString();
    }

    // ------------------------------------------------------------ BDD

    void diagramBdd() {
        if (comp.isEmpty()) return;
        CdcGen.D d = g.new D();
        List<String> cs = new ArrayList<>(comp.values());
        int perRow = cs.size() <= 7 ? cs.size() : (cs.size() + 1) / 2;
        double gap = 40, rowY = 230, rowH = 0;
        double[] widths = new double[cs.size()];
        for (int i = 0; i < cs.size(); i++) widths[i] = Math.max(160, CdcGen.blockW(g.nameOf.get(cs.get(i))));
        double maxRowW = 0;
        for (int r = 0; r * perRow < cs.size(); r++) {
            double w = 0;
            for (int i = r * perRow; i < Math.min(cs.size(), (r + 1) * perRow); i++) w += widths[i] + gap;
            maxRowW = Math.max(maxRowW, w - gap);
        }
        double left = 40;
        double sw = Math.max(200, CdcGen.blockW(g.sys));
        double sx = left + maxRowW / 2 - sw / 2, sy = 50;
        d.shape("Class", g.sysId, sx, sy, sw, 80);
        for (int r = 0; r * perRow < cs.size(); r++) {
            int a = r * perRow, b = Math.min(cs.size(), (r + 1) * perRow);
            double w = 0;
            for (int i = a; i < b; i++) w += widths[i] + gap;
            w -= gap;
            double x = left + (maxRowW - w) / 2;
            for (int i = a; i < b; i++) {
                d.shape("Class", cs.get(i), x, rowY + r * 150, widths[i], 80);
                x += widths[i] + gap;
            }
        }
        // compositions en arbre (lignes orthogonales)
        int n = cs.size();
        for (int i = 0; i < n; i++) {
            String c = cs.get(i);
            double[] cb = d.box.get(c);
            double cx = cb[0] + cb[2] / 2, top = cb[1];
            double ax = sx + sw * (i + 1) / (n + 1.0);
            double busY = sy + 80 + 40 + (top - rowY) / 150 * 0;
            List<double[]> pts = new ArrayList<>();
            pts.add(new double[]{cx, top});
            if (top > rowY + 1) { // rangée suivante : passer entre deux blocs de la première rangée
                double gx = Double.NaN;
                for (int j = 0; j + 1 < Math.min(perRow, n); j++) {
                    double[] b1 = d.box.get(cs.get(j)), b2 = d.box.get(cs.get(j + 1));
                    double mid = (b1[0] + b1[2] + b2[0]) / 2;
                    if (Double.isNaN(gx) || Math.abs(mid - cx) < Math.abs(gx - cx)) gx = mid;
                }
                if (Double.isNaN(gx)) gx = cb[0] - 15;
                pts.add(new double[]{cx, top - 22});
                pts.add(new double[]{gx, top - 22});
                pts.add(new double[]{gx, busY});
            } else {
                pts.add(new double[]{cx, busY});
            }
            pts.add(new double[]{ax, busY});
            pts.add(new double[]{ax, sy + 80});
            assocPath(d, bomId.get(c), partOf.get(c), bomEnd.get(c), c, g.sysId, pts);
        }
        g.diagram(d, "Architecture logique", SYSML_BDD, "Class Diagram", FEAT, pkgLog, null, "BDD-Architecture");
    }

    void assocPath(CdcGen.D d, String as, String endA, String endB, String a, String b, List<double[]> pts) {
        String r1 = d.vid(), r2 = d.vid();
        d.use(endA);
        d.use(endB);
        double[] p0 = pts.get(0), p1 = pts.get(pts.size() - 1);
        String extra = "\t<compartment compartmentID='TAGGED_VALUES'/>\n" + CdcGen.D.CONV
            + "\t<nameVisible xmi:value='true'/>\n\t<mdOwnedViews>\n"
            + "\t\t<mdElement elementClass='Role' xmi:id='" + r1 + "'>\n\t\t\t<elementID xmi:idref='" + endA + "'/>\n\t\t\t<geometry>"
            + geo(p0[0] - 5, p0[1] - 5, 10, 10) + "</geometry>\n\t\t\t<compartment compartmentID='TAGGED_VALUES'/>\n\t\t\t<mdOwnedViews/>\n\t\t</mdElement>\n"
            + "\t\t<mdElement elementClass='Role' xmi:id='" + r2 + "'>\n\t\t\t<elementID xmi:idref='" + endB + "'/>\n\t\t\t<geometry>"
            + geo(p1[0] - 5, p1[1] - 5, 10, 10) + "</geometry>\n\t\t\t<compartment compartmentID='TAGGED_VALUES'/>\n\t\t\t<mdOwnedViews/>\n\t\t</mdElement>\n"
            + "\t</mdOwnedViews>\n\t<associationFirstEndID xmi:idref='" + r1 + "'/>\n\t<associationSecondEndID xmi:idref='" + r2 + "'/>\n";
        d.path("Association", as, a, b, pts, extra);
    }

    // ------------------------------------------------------------ IBD

    /** Place les ports d'une part sur le côté qui fait face à leur correspondant. */
    static final class PortPlace {
        String port, side, partner;
        double x, y;
    }

    void diagramIbd() {
        if (comp.isEmpty()) return;
        CdcGen.D d = g.new D();
        List<String> cs = new ArrayList<>(comp.values());
        Map<String, double[]> box = hubLayout(cs, conns);
        Map<String, List<PortPlace>> sides = placePorts(box, conns, null);
        for (String c : cs) {
            double[] b = box.get(c);
            List<String> kids = portViews(d, b, sides.getOrDefault(c, List.of()));
            String v = view(d, "Part", partOf.get(c), b[0], b[1], b[2], b[3], null, kids);
            d.views.add(xmlOf(v));
        }
        for (String[] cn : conns) d.views.add(connView(d, cn[0], cn[2], cn[4], cn[6], cn[7], cn[5]));
        g.diagram(d, "Architecture logique interne", SYSML_IBD, "Composite Structure Diagram", FEAT, g.sysId, g.sysId, null);
    }

    /** Disposition en étoile : le composant le plus connecté au centre, ses voisins autour. */
    Map<String, double[]> hubLayout(List<String> cs, List<String[]> cn) {
        Map<String, Integer> deg = new HashMap<>();
        Map<String, LinkedHashSet<String>> nb = new HashMap<>();
        for (String c : cs) { deg.put(c, 0); nb.put(c, new LinkedHashSet<>()); }
        for (String[] c : cn) {
            if (!deg.containsKey(c[1]) || !deg.containsKey(c[3])) continue;
            deg.merge(c[1], 1, Integer::sum);
            deg.merge(c[3], 1, Integer::sum);
            nb.get(c[1]).add(c[3]);
            nb.get(c[3]).add(c[1]);
        }
        List<String> order = new ArrayList<>(cs);
        order.sort((x, y) -> deg.get(y) - deg.get(x));
        int[][] slots = {{1, 1}, {1, 0}, {1, 2}, {0, 1}, {2, 1}, {0, 0}, {0, 2}, {2, 0}, {2, 2}, {3, 0}, {3, 1}, {3, 2}, {4, 0}, {4, 1}, {4, 2}, {5, 0}, {5, 1}, {5, 2}};
        Map<String, int[]> at = new LinkedHashMap<>();
        String hub = order.isEmpty() ? null : order.get(0);
        List<String> seq = new ArrayList<>();
        if (hub != null) {
            seq.add(hub);
            List<String> n1 = new ArrayList<>(nb.get(hub));
            n1.sort((x, y) -> deg.get(y) - deg.get(x));
            for (String x : n1) if (!seq.contains(x)) seq.add(x);
            for (String x : order) if (!seq.contains(x)) seq.add(x);
        }
        for (int i = 0; i < seq.size() && i < slots.length; i++) at.put(seq.get(i), slots[i]);
        for (int i = slots.length; i < seq.size(); i++) at.put(seq.get(i), new int[]{6 + (i - slots.length) / 3, (i - slots.length) % 3});
        // compacter lignes / colonnes utilisées
        java.util.TreeSet<Integer> rows = new java.util.TreeSet<>(), cols = new java.util.TreeSet<>();
        for (int[] rc : at.values()) { rows.add(rc[0]); cols.add(rc[1]); }
        List<Integer> rl = new ArrayList<>(rows), cl = new ArrayList<>(cols);
        double[] colW = new double[cl.size()], rowH = new double[rl.size()];
        Map<String, double[]> sz = new HashMap<>();
        for (Map.Entry<String, int[]> e : at.entrySet()) {
            int np = ports.getOrDefault(e.getKey(), Map.of()).size();
            double w = Math.max(190, CdcGen.blockW(g.nameOf.get(e.getKey())) + 40), h = Math.max(100, 50 + np * 26);
            sz.put(e.getKey(), new double[]{w, h});
            int ri = rl.indexOf(e.getValue()[0]), ci = cl.indexOf(e.getValue()[1]);
            colW[ci] = Math.max(colW[ci], w);
            rowH[ri] = Math.max(rowH[ri], h);
        }
        double gapX = 230, gapY = 130, x0 = 70, y0 = 80;
        Map<String, double[]> box = new LinkedHashMap<>();
        for (String c : cs) {
            int[] rc = at.get(c);
            int ri = rl.indexOf(rc[0]), ci = cl.indexOf(rc[1]);
            double x = x0, y = y0;
            for (int i = 0; i < ci; i++) x += colW[i] + gapX;
            for (int i = 0; i < ri; i++) y += rowH[i] + gapY;
            double[] z = sz.get(c);
            box.put(c, new double[]{x + (colW[ci] - z[0]) / 2, y + (rowH[ri] - z[1]) / 2, z[0], z[1]});
        }
        return box;
    }

    void diagramContext() {
        if (ctxId == null) return;
        CdcGen.D d = g.new D();
        List<String> exts = new ArrayList<>(ctxPartOf.keySet());
        double sw = Math.max(200, CdcGen.blockW(g.sys) + 30);
        double extH = 70, gapY = 40;
        double colH = exts.size() * extH + (exts.size() - 1) * gapY;
        double sh = Math.max(140, Math.max(colH * 0.7, 40 + sysPortOfExt.size() * 30));
        double sx = 80, sy = 70 + Math.max(0, (colH - sh) / 2);
        Map<String, double[]> box = new LinkedHashMap<>();
        box.put(g.sysId, new double[]{sx, sy, sw, sh});
        double ex = sx + sw + 260;
        double ew = 0;
        for (String e : exts) ew = Math.max(ew, Math.max(170, CdcGen.blockW(g.nameOf.getOrDefault(e, "")) + 30));
        for (int i = 0; i < exts.size(); i++) box.put(exts.get(i), new double[]{ex, 70 + i * (extH + gapY), ew, extH});
        // connexions : (bloc A = système, port, bloc B = externe, port)
        List<String[]> cc = new ArrayList<>();
        for (String[] c : ctxConns) cc.add(new String[]{c[0], g.sysId, c[3], c[1], c[2], c[4], c[5], c[6]});
        Map<String, List<PortPlace>> sides = placePorts(box, cc, null);
        double[] b = box.get(g.sysId);
        d.views.add(xmlOf(view(d, "Part", ctxSysPart, b[0], b[1], b[2], b[3], null, portViews(d, b, sides.getOrDefault(g.sysId, List.of())))));
        for (String e : exts) {
            double[] be = box.get(e);
            d.views.add(xmlOf(view(d, "Part", ctxPartOf.get(e), be[0], be[1], be[2], be[3], null, portViews(d, be, sides.getOrDefault(e, List.of())))));
        }
        for (String[] c : cc) d.views.add(connView(d, c[0], c[2], c[4], c[6], c[7], c[5]));
        g.diagram(d, "Contexte d'architecture", SYSML_IBD, "Composite Structure Diagram", FEAT, ctxId, ctxId, null);
    }

    Map<String, List<PortPlace>> placePorts(Map<String, double[]> box, List<String[]> cns, Object unused) {
        Map<String, List<PortPlace>> out = new LinkedHashMap<>();
        Map<String, PortPlace> byPort = new HashMap<>();
        for (String[] c : cns) {
            for (int k = 0; k < 2; k++) {
                String blk = k == 0 ? c[1] : c[3], port = k == 0 ? c[2] : c[4], other = k == 0 ? c[3] : c[1];
                if (byPort.containsKey(blk + "|" + port)) continue;
                double[] a = box.get(blk), o = box.get(other);
                double dx = (o[0] + o[2] / 2) - (a[0] + a[2] / 2), dy = (o[1] + o[3] / 2) - (a[1] + a[3] / 2);
                PortPlace p = new PortPlace();
                p.port = port;
                p.partner = other;
                boolean overlapY = o[1] < a[1] + a[3] && o[1] + o[3] > a[1];
                if (overlapY || Math.abs(dx) > Math.abs(dy) * 1.2) p.side = dx >= 0 ? "R" : "L";
                else p.side = dy >= 0 ? "B" : "T";
                byPort.put(blk + "|" + port, p);
                out.computeIfAbsent(blk, z -> new ArrayList<>()).add(p);
            }
        }
        // ports non connectés : côté gauche
        for (Map.Entry<String, double[]> e : box.entrySet()) {
            for (String p : ports.getOrDefault(e.getKey(), Map.of()).values()) {
                if (byPort.containsKey(e.getKey() + "|" + p)) continue;
                if (e.getKey().equals(g.sysId) && !sysPortOfExt.containsValue(p)) continue;
                PortPlace pp = new PortPlace();
                pp.port = p;
                pp.side = "L";
                byPort.put(e.getKey() + "|" + p, pp);
                out.computeIfAbsent(e.getKey(), z -> new ArrayList<>()).add(pp);
            }
        }
        for (Map.Entry<String, List<PortPlace>> e : out.entrySet()) {
            double[] b = box.get(e.getKey());
            for (String s : new String[]{"L", "R", "T", "B"}) {
                List<PortPlace> l = new ArrayList<>();
                for (PortPlace p : e.getValue()) if (p.side.equals(s)) l.add(p);
                // trier selon la position du partenaire pour éviter les croisements
                l.sort((p1, p2) -> {
                    double[] o1 = p1.partner == null ? b : box.get(p1.partner), o2 = p2.partner == null ? b : box.get(p2.partner);
                    return s.equals("L") || s.equals("R") ? Double.compare(o1[1], o2[1]) : Double.compare(o1[0], o2[0]);
                });
                for (int i = 0; i < l.size(); i++) {
                    PortPlace p = l.get(i);
                    double f = (i + 1.0) / (l.size() + 1.0);
                    if (s.equals("L")) { p.x = b[0] - 8; p.y = b[1] + b[3] * f - 8; }
                    else if (s.equals("R")) { p.x = b[0] + b[2] - 8; p.y = b[1] + b[3] * f - 8; }
                    else if (s.equals("T")) { p.x = b[0] + b[2] * f - 8; p.y = b[1] - 8; }
                    else { p.x = b[0] + b[2] * f - 8; p.y = b[1] + b[3] - 8; }
                }
            }
        }
        return out;
    }

    final Map<String, PortPlace> placed = new HashMap<>();

    List<String> portViews(CdcGen.D d, double[] b, List<PortPlace> pl) {
        List<String> kids = new ArrayList<>();
        for (PortPlace p : pl) {
            String name = portName.getOrDefault(p.port, "");
            double tw = Math.max(20, name.length() * 6.2);
            double tx, ty;
            switch (p.side) {
                case "L": tx = p.x - tw - 2; ty = p.y - 12; break;
                case "R": tx = p.x + 18; ty = p.y - 12; break;
                case "T": tx = p.x + 18; ty = p.y - 14; break;
                default: tx = p.x + 18; ty = p.y + 16; break;
            }
            String tb = textBox(d, name, tx, ty);
            String v = view(d, "Port", p.port, p.x, p.y, 16, 16, null, List.of(tb));
            placed.put(p.port, p);
            kids.add(xmlOf(v));
        }
        return kids;
    }

    double[] portPoint(String port) {
        PortPlace p = placed.get(port);
        switch (p.side) {
            case "L": return new double[]{p.x, p.y + 8};
            case "R": return new double[]{p.x + 16, p.y + 8};
            case "T": return new double[]{p.x + 8, p.y};
            default: return new double[]{p.x + 8, p.y + 16};
        }
    }

    /** Connecteur de portA (source) vers portB (cible). */
    String connView(CdcGen.D d, String id, String portA, String portB, String endA, String endB, String flux) {
        PortPlace pa = placed.get(portA), pb = placed.get(portB);
        double[] a = portPoint(portA), b = portPoint(portB);
        List<double[]> pts = new ArrayList<>();
        boolean ha = pa.side.equals("L") || pa.side.equals("R"), hb = pb.side.equals("L") || pb.side.equals("R");
        pts.add(a);
        if (ha && hb) {
            if (Math.abs(a[1] - b[1]) > 1) {
                double mx = (a[0] + b[0]) / 2;
                pts.add(new double[]{mx, a[1]});
                pts.add(new double[]{mx, b[1]});
            }
        } else if (!ha && !hb) {
            if (Math.abs(a[0] - b[0]) > 1) {
                double my = (a[1] + b[1]) / 2;
                pts.add(new double[]{a[0], my});
                pts.add(new double[]{b[0], my});
            }
        } else if (ha) {
            pts.add(new double[]{b[0], a[1]});
        } else {
            pts.add(new double[]{a[0], b[1]});
        }
        pts.add(b);
        // nom du flux au milieu du plus long segment
        double best = -1;
        double[] np = {0, 0};
        for (int i = 0; i + 1 < pts.size(); i++) {
            double[] p = pts.get(i), q = pts.get(i + 1);
            double len = Math.hypot(q[0] - p[0], q[1] - p[1]);
            if (len > best) {
                best = len;
                boolean horiz = Math.abs(q[1] - p[1]) < 1;
                np = horiz ? new double[]{(p[0] + q[0]) / 2 - flux.length() * 3.1, p[1] + 3} : new double[]{p[0] + 5, (p[1] + q[1]) / 2 - 6};
            }
        }
        // extrémités : la première vue liée est la cible
        List<double[]> rev = new ArrayList<>(pts);
        java.util.Collections.reverse(rev);
        String vb = d.vid(), va = d.vid();
        String ceB = "<mdElement elementClass='ConnectorEnd' xmi:id='" + vb + "'>\n\t<elementID xmi:idref='" + endB + "'/>\n\t<geometry>"
            + geo(b[0] - 5, b[1] - 5, 10, 10) + "</geometry>\n\t<compartment compartmentID='TAGGED_VALUES'/>\n\t<mdOwnedViews/>\n</mdElement>";
        String ceA = "<mdElement elementClass='ConnectorEnd' xmi:id='" + va + "'>\n\t<elementID xmi:idref='" + endA + "'/>\n\t<geometry>"
            + geo(a[0] - 5, a[1] - 5, 10, 10) + "</geometry>\n\t<compartment compartmentID='TAGGED_VALUES'/>\n\t<mdOwnedViews/>\n</mdElement>";
        d.use(endA);
        d.use(endB);
        return link(d, "Connector", id, d.view.get(portB), d.view.get(portA), rev, flux, np, List.of(ceB, ceA));
    }

    // ------------------------------------------------------------ activité

    void diagramActivity(String nom, String aid, List<Step> steps, List<String> lanes, Map<String, String> partition, String init, String fin, List<String[]> flows) {
        CdcGen.D d = g.new D();
        // largeurs des couloirs
        Map<String, Double> laneW = new LinkedHashMap<>();
        List<String> ls = new ArrayList<>(lanes);
        boolean noLane = ls.isEmpty();
        if (noLane) ls.add("");
        Map<String, Double> actW = new HashMap<>();
        for (Step s : steps) {
            double w = Math.min(190, Math.max(120, s.name.length() * 6.4 + 34));
            actW.put(s.node, w);
            String k = s.comp == null ? ls.get(0) : s.comp;
            double need = w + 80 + (s.cond.isEmpty() ? 0 : 70);
            laneW.merge(k, need, Math::max);
        }
        double lx = 60, ly = 50, headH = 40;
        Map<String, double[]> laneBox = new LinkedHashMap<>();
        double x = lx;
        for (String c : ls) {
            double w = Math.max(220, laneW.getOrDefault(c, 220.0));
            laneBox.put(c, new double[]{x, ly, w, 0});
            x += w;
        }
        double totalW = x - lx;
        java.util.function.Function<String, double[]> laneOf = c -> laneBox.get(c == null || !laneBox.containsKey(c) ? ls.get(0) : c);
        // positions verticales
        Map<String, double[]> pos = new LinkedHashMap<>();
        double y = ly + headH + 30;
        double[] l0 = laneOf.apply(steps.get(0).comp);
        pos.put(init, new double[]{l0[0] + l0[2] / 2 - 9, y, 18, 18});
        y += 18 + 45;
        for (Step s : steps) {
            double[] lb = laneOf.apply(s.comp);
            double w = actW.get(s.node), h = s.name.length() * 6.4 + 34 > 190 ? 52 : 40;
            boolean condLane = false;
            for (Step o2 : steps) if (!o2.cond.isEmpty() && laneOf.apply(o2.comp) == lb) condLane = true;
            double ax = lb[0] + (lb[2] - (condLane ? 70 : 0)) / 2 - w / 2;
            pos.put(s.node, new double[]{ax, y, w, h});
            y += h + (s.pinOut != null ? 60 : 45);
            if (s.dec != null) {
                double cx = ax + w / 2;
                pos.put(s.dec, new double[]{cx - 15, y, 30, 30});
                if (s.decFinal != null) pos.put(s.decFinal, new double[]{cx + 75, y + 6, 18, 18});
                y += 30 + 45;
            }
        }
        Step last = steps.get(steps.size() - 1);
        double[] ll = laneOf.apply(last.comp);
        double[] lastBox = pos.get(last.node);
        pos.put(fin, new double[]{lastBox[0] + lastBox[2] / 2 - 9, y, 18, 18});
        y += 18 + 40;
        double laneH = y - ly;
        // vues des nœuds, regroupées par couloir
        Map<String, List<String>> cell = new LinkedHashMap<>();
        for (String c : ls) cell.put(c, new ArrayList<>());
        Map<String, String> nodeLane = new HashMap<>();
        nodeLane.put(init, keyOf(steps.get(0).comp, ls));
        nodeLane.put(fin, keyOf(last.comp, ls));
        for (Step s : steps) {
            String k = keyOf(s.comp, ls);
            nodeLane.put(s.node, k);
            if (s.dec != null) nodeLane.put(s.dec, k);
            if (s.decFinal != null) nodeLane.put(s.decFinal, k);
        }
        Map<String, String> pinSide = new HashMap<>();
        for (Step s : steps) {
            if (s.pinOut != null) pinSide.put(s.pinOut, "B");
            if (s.pinIn != null) pinSide.put(s.pinIn, "T");
        }
        String[] order = new String[pos.size()];
        pos.keySet().toArray(order);
        for (String n : order) {
            double[] b = pos.get(n);
            String cls;
            List<String> kids = new ArrayList<>();
            if (n.equals(init) || n.equals(fin) || n.startsWith("_6tm_fin")) cls = "PseudoNode";
            else if (n.startsWith("_6tm_dec")) cls = "Decision";
            else {
                cls = "CallBehaviorAction";
                Step s = null;
                for (Step t : steps) if (t.node.equals(n)) s = t;
                if (s != null && s.pinIn != null) kids.add(pinView(d, s.pinIn, b[0] + b[2] / 2 - 6, b[1] - 6, 0, g.nameOf.get(s.pinIn), true));
                if (s != null && s.pinOut != null) kids.add(pinView(d, s.pinOut, b[0] + b[2] / 2 - 6, b[1] + b[3] - 6, 2, g.nameOf.get(s.pinOut), false));
            }
            String v = view(d, cls, n, b[0], b[1], b[2], b[3], null, kids);
            cell.get(nodeLane.get(n)).add(xmlOf(v));
        }
        // flux
        double chan = lx + totalW - 18;
        int altN = 0;
        for (String[] f : flows) {
            String src = f[2], tgt = f[3];
            double[] sb = box(d, pos, src), tb = box(d, pos, tgt);
            if (sb == null || tb == null) continue;
            List<double[]> pts = new ArrayList<>();
            boolean isElse = "else".equals(f[4]);
            boolean toSideFinal = isElse && tgt.startsWith("_6tm_fin") && !tgt.equals(fin);
            double sx = sb[0] + sb[2] / 2, sy = sb[1] + sb[3], tx = tb[0] + tb[2] / 2, ty = tb[1];
            double[] np = null;
            if (toSideFinal) {
                pts.add(new double[]{sb[0] + sb[2], sb[1] + sb[3] / 2});
                pts.add(new double[]{tb[0], sb[1] + sb[3] / 2});
                np = new double[]{sb[0] + sb[2] + 6, sb[1] + sb[3] / 2 - 15};
            } else if (isElse) {
                // retour / saut vers une autre action : par le canal à droite
                double cx = chan - (altN++ % 4) * 8;
                double ym = tb[1] + tb[3] / 2;
                pts.add(new double[]{sb[0] + sb[2], sb[1] + sb[3] / 2});
                pts.add(new double[]{cx, sb[1] + sb[3] / 2});
                pts.add(new double[]{cx, ym});
                pts.add(new double[]{tb[0] + tb[2], ym});
                np = new double[]{sb[0] + sb[2] + 6, sb[1] + sb[3] / 2 - 15};
            } else {
                pts.add(new double[]{sx, sy});
                if (Math.abs(sx - tx) > 1) {
                    double my = sy + (ty - sy) / 2;
                    pts.add(new double[]{sx, my});
                    pts.add(new double[]{tx, my});
                }
                pts.add(new double[]{tx, ty});
                if (f[4] != null) np = new double[]{sx + 6, sy + 4};
            }
            String guard = f[4] == null ? null : "[" + f[4] + "]";
            List<double[]> rev = new ArrayList<>(pts);
            java.util.Collections.reverse(rev);
            String fv = link(d, f[1].equals("uml:ObjectFlow") ? "ObjectFlow" : "ControlFlow", f[0], d.view.get(tgt), d.view.get(src), rev, guard, np, null);
            String k = nodeLane.getOrDefault(src, nodeLane.getOrDefault(ownerNode(steps, src), ls.get(0)));
            cell.get(k).add(fv);
        }
        // couloirs
        if (noLane) {
            d.views.addAll(cell.get(""));
        } else {
            List<String> lk = new ArrayList<>();
            for (String c : ls) {
                double[] lb = laneBox.get(c);
                lk.add(xmlOf(view(d, "SwimlaneHeader", partition.get(c), lb[0], ly, lb[2], headH, null, null)));
                lk.add(xmlOf(view(d, "SwimlaneCell", null, lb[0], ly + headH, lb[2], laneH - headH, null, cell.get(c))));
            }
            d.views.add(xmlOf(view(d, "Swimlane", null, lx, ly, totalW, laneH, null, lk)));
        }
        g.diagram(d, nom, SYSML_ACT, "Activity Diagram", FEAT, aid, aid, "AD-Scénario");
    }

    static String keyOf(String comp, List<String> ls) {
        return comp != null && ls.contains(comp) ? comp : ls.get(0);
    }

    static String ownerNode(List<Step> steps, String pin) {
        for (Step s : steps) if (pin.equals(s.pinOut) || pin.equals(s.pinIn)) return s.node;
        return pin;
    }

    double[] box(CdcGen.D d, Map<String, double[]> pos, String n) {
        double[] b = pos.get(n);
        if (b != null) return b;
        return d.box.get(n);
    }

    String pinView(CdcGen.D d, String pin, double x, double y, int edge, String name, boolean top) {
        String tb = textBox(d, name == null ? "" : name, x + 16, top ? y - 12 : y + 12);
        String v = view(d, "Pin", pin, x, y, 12, 12, "\t<edge xmi:value='" + edge + "'/>\n", List.of(tb));
        return xmlOf(v);
    }
}
