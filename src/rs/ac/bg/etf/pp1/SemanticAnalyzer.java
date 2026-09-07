package rs.ac.bg.etf.pp1;

import org.apache.log4j.Logger;

import rs.ac.bg.etf.pp1.ast.*;
import rs.etf.pp1.symboltable.Tab;
import rs.etf.pp1.symboltable.concepts.Obj;
import rs.etf.pp1.symboltable.concepts.Struct;

public class SemanticAnalyzer extends VisitorAdaptor {

    private boolean errorDetected = false;
    Logger log = Logger.getLogger(getClass());

    private Obj curProg;
    private Struct currentType;
    private int constValue;
    private Struct constType;
    private int nVars;

    private Struct boolTypeCache = null;

    private Struct getBoolType() {
        if (boolTypeCache == null) {
            boolTypeCache = Tab.find("bool").getType();
        }
        return boolTypeCache;
    }

    private Obj mainMethod;

    private java.util.List<Struct> actualParameters = new java.util.ArrayList<>();


    private boolean isIntCompatible(Struct s) {
        return s.equals(Tab.intType);
    }
    
    public void report_error(String message, SyntaxNode info) {
        errorDetected = true;
        StringBuilder msg = new StringBuilder(message);
        int line = (info == null) ? 0 : info.getLine();
        if (line != 0)
            msg.append(" na liniji: ").append(line);
        log.error(msg.toString());
    }

    public void report_info(String message, SyntaxNode info) {
        StringBuilder msg = new StringBuilder(message);
        int line = (info == null) ? 0 : info.getLine();
        if (line != 0)
            msg.append(" na liniji ").append(line);
        log.info(msg.toString());
    }

    public boolean passed() {
        return !errorDetected;
    }

    // ==========	===============================================================
    // Program
    // =========================================================================

    @Override
    public void visit(ProgName progName) {
        curProg = Tab.insert(Obj.Prog, progName.getI1(), Tab.noType);
        Tab.openScope();
    }

    @Override
    public void visit(Program program) {
        nVars = Tab.currentScope().getnVars();
        Tab.chainLocalSymbols(curProg);
        Tab.closeScope();
        if (mainMethod == null) {
            report_error("Program nema metodu main", program);
        }
    }

    // =========================================================================
    // Type
    // =========================================================================

    @Override
    public void visit(Type type) {
        Obj typeObj = Tab.find(type.getI1());
        if (typeObj == Tab.noObj) {
            report_error("Tip '" + type.getI1() + "' nije deklarisan", type);
            type.struct = currentType = Tab.noType;
        } else if (typeObj.getKind() != Obj.Type) {
            report_error("Ime '" + type.getI1() + "' ne oznacava tip podatka", type);
            type.struct = currentType = Tab.noType;
        } else {
            type.struct = currentType = typeObj.getType();
        }
    }

    // =========================================================================
    // Const declarations
    // =========================================================================

    @Override
    public void visit(Constant_i constant_i) {
        constValue = constant_i.getN1();
        constType  = Tab.intType;
    }

    @Override
    public void visit(Constant_c constant_c) {
        constValue = constant_c.getC1();
        constType  = Tab.charType;
    }

    @Override
    public void visit(Constant_b constant_b) {
        constValue = constant_b.getB1();
        constType  = getBoolType();
    }

    @Override
    public void visit(ConDecl conDecl) {
        if (Tab.currentScope().findSymbol(conDecl.getI1()) != null) {
            report_error("Konstanta '" + conDecl.getI1() + "' je vec deklarisana u ovom opsegu", conDecl);
            return;
        }
        if (!constType.equals(currentType)) {
            report_error("Tip vrednosti konstante '" + conDecl.getI1() +
                         "' nije ekvivalentan sa deklarisanim tipom", conDecl);
            return;
        }
        Obj obj = Tab.insert(Obj.Con, conDecl.getI1(), currentType);
        obj.setAdr(constValue);
    }

    // =========================================================================
    // Var declarations
    // =========================================================================

    @Override
    public void visit(VarDecl_ident varDecl_ident) {
        if (Tab.currentScope().findSymbol(varDecl_ident.getI1()) != null) {
            report_error("Promenljiva '" + varDecl_ident.getI1() + "' je vec deklarisana u ovom opsegu", varDecl_ident);
        } else {
            Tab.insert(Obj.Var, varDecl_ident.getI1(), currentType);
        }
    }

    @Override
    public void visit(VarDecl_arr varDecl_arr) {
        if (Tab.currentScope().findSymbol(varDecl_arr.getI1()) != null) {
            report_error("Promenljiva '" + varDecl_arr.getI1() + "' je vec deklarisana u ovom opsegu", varDecl_arr);
        } else {
            Tab.insert(Obj.Var, varDecl_arr.getI1(), new Struct(Struct.Array, currentType));
        }
    }


    // =========================================================================
    // Method declarations
    // =========================================================================

    @Override
    public void visit(MethodName methodName) {
        String name = methodName.getI1();
        if (Tab.currentScope().findSymbol(name) != null) {
            report_error("Metoda '" + name + "' je vec deklarisana u ovom opsegu", methodName);
            return;
        }
        if (!"main".equals(name)) {
        	report_error("Za A nivo sme biti deklarisana samo funkcija main", methodName);
        }
        methodName.obj = mainMethod = Tab.insert(Obj.Meth, name, Tab.noType);
        Tab.openScope();
    }

    @Override
    public void visit(MethodDecl methodDecl) {
        Tab.chainLocalSymbols(mainMethod);
        Tab.closeScope();
    }

    // =========================================================================
    // Statements
    // =========================================================================

    @Override
    public void visit(Statement_read statement_read) {
        Obj obj = statement_read.getDesignator().obj;
        if (obj.getKind() != Obj.Var && obj.getKind() != Obj.Elem) {
            report_error("Argument naredbe read mora biti promenljiva, element niza ili polje objekta", statement_read);
            return;
        }
        Struct t = obj.getType();
        if (!t.equals(Tab.intType) && !t.equals(Tab.charType) && !t.equals(getBoolType())) {
            report_error("Argument naredbe read mora biti tipa int, char ili bool", statement_read);
        }
    }

    @Override
    public void visit(Statement_printExprNumber statement_printExprNumber) {
        Struct t = statement_printExprNumber.getExpr().struct;
        if (t.getKind() != Struct.Array && !t.equals(Tab.intType) && !t.equals(Tab.charType) && !t.equals(getBoolType())) {
            report_error("Argument naredbe print mora biti tipa int, char ili bool", statement_printExprNumber);
        }  //Struct.Array ce nam trebati za modif mozda
    }

    @Override
    public void visit(Statement_printExpr statement_printExpr) {
        Struct t = statement_printExpr.getExpr().struct;
        if (t.getKind() != Struct.Array && !t.equals(Tab.intType) && !t.equals(Tab.charType) && !t.equals(getBoolType())) {
            report_error("Argument naredbe print mora biti tipa int, char ili bool", statement_printExpr);
        }
    }
    
    @Override
    public void visit(AssignPart_findAny assignPart_findAny) {
        Obj arr = assignPart_findAny.getDesignatorBase().obj;
        if (arr == Tab.noObj) {
            return;
        }
        if (arr.getType().getKind() != Struct.Array) {
            report_error("Argument sa desne strane jednakosti mora biti jednodimenzionalni niz", assignPart_findAny);
            return;
        }
        Struct elemType = arr.getType().getElemType();
        if (!elemType.equals(Tab.intType) && !elemType.equals(Tab.charType) && !elemType.equals(getBoolType())) {
            report_error("Tip niza mora biti ugradjenog tipa", assignPart_findAny);
            return;
        }
        if (!assignPart_findAny.getExpr().struct.assignableTo(elemType)) {
            report_error("Tip izraza mora biti kompatibilan sa tipom elementa niza", assignPart_findAny);
        }
    }
    
    
    // pomocne smene
    @Override public void visit(TernaryCondEnd ternaryCondEnd)     {}
    @Override public void visit(TernaryThenEnd ternaryThenEnd)     {}
    @Override public void visit(DesignatorArrayStart designatorArrayStart) {}


    // =========================================================================
    // DesignatorStatement
    // =========================================================================

    @Override
    public void visit(DesignatorStatement_assign designatorStatement_assign) {
        Obj dest = designatorStatement_assign.getDesignator().obj;
        AssignPart assignPart = designatorStatement_assign.getAssignPart();

        if (assignPart instanceof AssignPart_findAny) {
            if (dest == Tab.noObj) {
                return;
            }
            if (dest.getKind() != Obj.Var || !dest.getType().equals(getBoolType())) {
                report_error("Argument sa leve strane jednakosti mora biti promenljiva tipa bool", designatorStatement_assign);
            }
            return;
        }

        if (assignPart instanceof AssignPart_Expr) {
            if (dest == Tab.noObj) {
                return;
            }
            if (dest.getKind() != Obj.Var && dest.getKind() != Obj.Elem) {
                report_error("Leva strana dodele mora biti promenljiva, element niza ili polje objekta", designatorStatement_assign);
                return;
            }
            Struct srcType = ((AssignPart_Expr) assignPart).getExpr().struct;
            Struct dstType = dest.getType();
            if (!srcType.assignableTo(dstType)) {
                report_error("Tip izraza nije kompatibilan pri dodeli sa tipom odredista", designatorStatement_assign);
            }
        }
    }

    @Override
    public void visit(DesignatorStatement_inc designatorStatement_inc) {
        Obj obj = designatorStatement_inc.getDesignator().obj;
        if (obj.getKind() != Obj.Var && obj.getKind() != Obj.Elem) {
            report_error("Operand operatora ++ mora biti promenljiva, element niza ili polje objekta", designatorStatement_inc);
            return;
        }
        if (!obj.getType().equals(Tab.intType)) {
            report_error("Operand operatora ++ mora biti tipa int", designatorStatement_inc);
        }
    }

    @Override
    public void visit(DesignatorStatement_dec designatorStatement_dec) {
        Obj obj = designatorStatement_dec.getDesignator().obj;
        if (obj.getKind() != Obj.Var && obj.getKind() != Obj.Elem) {
            report_error("Operand operatora -- mora biti promenljiva, element niza ili polje objekta", designatorStatement_dec);
            return;
        }
        if (!obj.getType().equals(Tab.intType)) {
            report_error("Operand operatora -- mora biti tipa int", designatorStatement_dec);
        }
    }

    @Override
    public void visit(DesignatorStatement_actpars designatorStatement_actpars) {
        Obj func = designatorStatement_actpars.getDesignator().obj;
        if (func == Tab.noObj || func.getKind() != Obj.Meth) {
            report_error("'" + func.getName() + "' nije metoda ili globalna funkcija", designatorStatement_actpars);
        } else {
            //reportSymbolUsage(designatorStatement_actpars.getLine(), func.getName(), func);
            checkActualParameters(func, designatorStatement_actpars);
        }
        actualParameters.clear();
    }
    

    // =========================================================================
    // Actual parameters
    // =========================================================================

    @Override
    public void visit(ActParsMore_expr actParsMore_expr) {
        actualParameters.add(actParsMore_expr.getExpr().struct);
    }

    @Override
    public void visit(ActParsMore_more actParsMore_more) {
        actualParameters.add(0, actParsMore_more.getExpr().struct);
    }

    private void checkActualParameters(Obj func, SyntaxNode node) {
        int formalCount = func.getLevel();
        if (formalCount != actualParameters.size()) {
            report_error("Pogresan broj argumenata za poziv metode '" + func.getName() +
                         "': ocekivano " + formalCount + ", dato " + actualParameters.size(), node);
            return;
        }
        int i = 0;
        for (Obj formal : func.getLocalSymbols()) {
            if (i >= formalCount) break;
            Struct actual = actualParameters.get(i);
            if (!actual.assignableTo(formal.getType())) {
                report_error("Argument " + (i + 1) + " poziva metode '" + func.getName() +
                             "': tip nije kompatibilan sa formalnim parametrom '" + formal.getName() + "'", node);
            }
            i++;
        }
    }
    
    private void reportSymbolUsage(int line, String name, Obj obj) {
        log.info("Pretraga na " + line + "(" + name + "), nadjeno " + obj);
    }
    
    
    // =========================================================================
    // Designator
    // =========================================================================
    
    @Override
    public void visit(Designator_ident designator_ident) {
        String name = designator_ident.getI1();
        int    line = designator_ident.getLine();
        Obj    obj  = Tab.find(name);

        if (obj == Tab.noObj) {
            report_error("Simbol '" + name + "' nije deklarisan", designator_ident);
            designator_ident.obj = Tab.noObj;
            return;
        }

        if (obj.getKind() == Obj.Con) {
            reportSymbolUsage(line, name, obj);
        } else if (obj.getKind() == Obj.Var && obj.getLevel() == 0) {
            reportSymbolUsage(line, name, obj);
        } else if (obj.getKind() == Obj.Var && obj.getLevel() == 1) {
            reportSymbolUsage(line, name, obj);
        } else if (obj.getKind() == Obj.Meth) {
            reportSymbolUsage(line, name, obj);
        }

        designator_ident.obj = obj;
    }

    @Override
    public void visit(DesignatorBase_ident designatorBase_ident) {
        String name = designatorBase_ident.getI1();
        int    line = designatorBase_ident.getLine();
        Obj    obj  = Tab.find(name);

        if (obj == Tab.noObj) {
            report_error("Simbol '" + name + "' nije deklarisan", designatorBase_ident);
            designatorBase_ident.obj = Tab.noObj;
            return;
        }

        if (obj.getKind() == Obj.Con) {
            reportSymbolUsage(line, name, obj);
        } else if (obj.getKind() == Obj.Var && obj.getLevel() == 0) {
            reportSymbolUsage(line, name, obj);
        } else if (obj.getKind() == Obj.Var && obj.getLevel() == 1) {
            reportSymbolUsage(line, name, obj);
        } else if (obj.getKind() == Obj.Meth) {
            reportSymbolUsage(line, name, obj);
        }

        designatorBase_ident.obj = obj;
    }

    @Override
    public void visit(DesignatorBase_expr designatorBase_expr) {
        Obj base = Tab.find(designatorBase_expr.getI1());
        if (base == Tab.noObj) {
            report_error("Simbol '" + designatorBase_expr.getI1() + "' nije deklarisan", designatorBase_expr);
            designatorBase_expr.obj = Tab.noObj;
            return;
        }
        reportSymbolUsage(designatorBase_expr.getLine(), designatorBase_expr.getI1(), base);
        if (base.getType().getKind() != Struct.Array) {
            report_error("Operator [] se moze koristiti samo uz nizove", designatorBase_expr);
            designatorBase_expr.obj = Tab.noObj;
            return;
        }
        Struct idxType = designatorBase_expr.getExpr().struct;
        if (!isIntCompatible(idxType)) {
            report_error("Indeks niza mora biti tipa int", designatorBase_expr);
        }
        Obj elemObj = new Obj(Obj.Elem,
                base.getName() + "[]",
                base.getType().getElemType());
        reportSymbolUsage(designatorBase_expr.getLine(), base.getName() + "[]", elemObj);
        designatorBase_expr.obj = elemObj;
    }

    @Override
    public void visit(FactorDotSuffix_length factorDotSuffix_length) {
    }

    @Override
    public void visit(FactorDotSuffix_none factorDotSuffix_none) {
    }

    @Override
    public void visit(FactorChoice_base factorChoice_base) {
        DesignatorBase base = factorChoice_base.getDesignatorBase();
        FactorDotSuffix suffix = factorChoice_base.getFactorDotSuffix();
        if (base == null || base.obj == Tab.noObj) {
            factorChoice_base.struct = Tab.noType;
            return;
        }
        if (suffix instanceof FactorDotSuffix_length) {
            if (base.obj.getType().getKind() != Struct.Array) {
                report_error("Operator .length se moze koristiti samo uz nizove", factorChoice_base);
                factorChoice_base.struct = Tab.noType;
            } else {
                factorChoice_base.struct = Tab.intType;
            }
        } else {
            if (base.obj.getKind() == Obj.Meth) {
                report_error("Metoda '" + base.obj.getName() + "' mora biti pozvana sa zagradama", factorChoice_base);
                factorChoice_base.struct = Tab.noType;
            } else {
                factorChoice_base.struct = base.obj.getType();
            }
        }
    }

    @Override
    public void visit(FactorChoice_call factorChoice_call) {
        DesignatorBase base = factorChoice_call.getDesignatorBase();
        if (base == null || base.obj == Tab.noObj) {
            factorChoice_call.struct = Tab.noType;
            actualParameters.clear();
            return;
        }
        if (!(factorChoice_call.getFactorDotSuffix() instanceof FactorDotSuffix_none)) {
            report_error("Poziv metode ne moze imati .length suffix", factorChoice_call);
            factorChoice_call.struct = Tab.noType;
            actualParameters.clear();
            return;
        }
        Obj func = base.obj;
        if (func.getKind() != Obj.Meth) {
            report_error("'" + func.getName() + "' nije metoda ili globalna funkcija", factorChoice_call);
            factorChoice_call.struct = Tab.noType;
        } else {
            checkActualParameters(func, factorChoice_call);
            factorChoice_call.struct = func.getType();
        }
        actualParameters.clear();
    }

    @Override
    public void visit(Designator_expr designator_expr) {
        Obj base = Tab.find(designator_expr.getI1());
        if (base == Tab.noObj) {
            report_error("Simbol '" + designator_expr.getI1() + "' nije deklarisan", designator_expr);
            designator_expr.obj = Tab.noObj;
            return;
        }
        reportSymbolUsage(designator_expr.getLine(), designator_expr.getI1(), base);
        if (base.getType().getKind() != Struct.Array) {
            report_error("Operator [] se moze koristiti samo uz nizove", designator_expr);
            designator_expr.obj = Tab.noObj;
            return;
        }
        Struct idxType = designator_expr.getExpr().struct;
        if (!isIntCompatible(idxType)) {
            report_error("Indeks niza mora biti tipa int", designator_expr);
        }
        Obj elemObj = new Obj(Obj.Elem,
                base.getName() + "[]",
                base.getType().getElemType());
        reportSymbolUsage(designator_expr.getLine(), base.getName() + "[]", elemObj);
        designator_expr.obj = elemObj;
    }

    // =========================================================================
    // FactorChoice
    // =========================================================================

    @Override
    public void visit(FactorChoice_num factorChoice_num) {
        factorChoice_num.struct = Tab.intType;
    }

    @Override
    public void visit(FactorChoice_char factorChoice_char) {
        factorChoice_char.struct = Tab.charType;
    }

    @Override
    public void visit(FactorChoice_bool factorChoice_bool) {
        factorChoice_bool.struct = getBoolType();
    }

    @Override
    public void visit(FactorChoice_newTypeExpr factorChoice_newTypeExpr) {
        if (!isIntCompatible(factorChoice_newTypeExpr.getExpr().struct)) {
            report_error("Velicina niza u new izrazu mora biti tipa int", factorChoice_newTypeExpr);
        }
        if (!currentType.equals(Tab.intType) && !currentType.equals(Tab.charType) && !currentType.equals(getBoolType())) {
        	report_error("Tip elementa mora biti tipa int, char ili bool", factorChoice_newTypeExpr);
        }
        factorChoice_newTypeExpr.struct = new Struct(Struct.Array, currentType);
    }

    @Override
    public void visit(FactorChoice_expr factorChoice_expr) {
        factorChoice_expr.struct = factorChoice_expr.getExpr().struct;
    }

    // =========================================================================
    // UnaryExpr
    // =========================================================================

    @Override
    public void visit(UnaryExpr_un unaryExprUn) {
        if (!isIntCompatible(unaryExprUn.getUnaryExpr().struct)) {
            report_error("Unarni minus se moze primeniti samo na izraz tipa int", unaryExprUn);
            unaryExprUn.struct = Tab.noType;
        } else {
            unaryExprUn.struct = Tab.intType;
        }
    }

    @Override
    public void visit(UnaryExpr_fac unaryExprFac) {
        unaryExprFac.struct = unaryExprFac.getFactorChoice().struct;
    }

    // =========================================================================
    // MulExpr
    // =========================================================================

    @Override
    public void visit(MulExpr_expr mulExpr_expr) {
        mulExpr_expr.struct = mulExpr_expr.getUnaryExpr().struct;
    }

    @Override
    public void visit(MulExpr_more mulExpr_more) {
        if (!isIntCompatible(mulExpr_more.getMulExpr().struct) ||
            !isIntCompatible(mulExpr_more.getUnaryExpr().struct)) {
            report_error("Operandi operatora * / % moraju biti tipa int", mulExpr_more);
        }
        mulExpr_more.struct = Tab.intType;
    }

    // =========================================================================
    // AddExpr
    // =========================================================================

    @Override
    public void visit(AddExpr_expr addExpr_expr) {
        addExpr_expr.struct = addExpr_expr.getMulExpr().struct;
    }

    @Override
    public void visit(AddExpr_more addExpr_more) {
        if (!isIntCompatible(addExpr_more.getAddExpr().struct) ||
            !isIntCompatible(addExpr_more.getMulExpr().struct)) {
            report_error("Operandi operatora + - moraju biti tipa int", addExpr_more);
        }
        addExpr_more.struct = Tab.intType;
    }

    // =========================================================================
    // RelExpr
    // =========================================================================

    @Override
    public void visit(RelExpr_expr relExpr_expr) {
        relExpr_expr.struct = relExpr_expr.getAddExpr().struct;
    }

    @Override
    public void visit(RelExpr_relop relExpr_relop) {
        Struct s1 = relExpr_relop.getAddExpr().struct;
        Struct s2 = relExpr_relop.getAddExpr1().struct;
        if (!s1.compatibleWith(s2)) {
            report_error("Tipovi u relacionom izrazu nisu medjusobno kompatibilni", relExpr_relop);
        }
        if (s1.isRefType() || s2.isRefType()) {
            Relop op = relExpr_relop.getRelop();
            if (!(op instanceof Relop_eq) && !(op instanceof Relop_not)) {
                report_error("Uz referentne tipove dozvoljeni su samo relacioni operatori == i !=", relExpr_relop);
            }
        }
        relExpr_relop.struct = getBoolType();
    }

    // =========================================================================
    // Expr
    // =========================================================================

    @Override
    public void visit(Expr_cond expr_cond) {
        expr_cond.struct = expr_cond.getRelExpr().struct;
    }

    @Override
    public void visit(Expr_ternary expr_ternary) {
        if (!expr_ternary.getRelExpr().struct.equals(getBoolType())) {
            report_error("Uslov ternarnog operatora mora biti tipa bool", expr_ternary);
        }
        Struct t1 = expr_ternary.getExpr().struct;
        Struct t2 = expr_ternary.getExpr1().struct;
        if (!t1.equals(t2)) {
            report_error("Oba izraza ternarnog operatora moraju biti istog tipa", expr_ternary);
        }
        expr_ternary.struct = t1;
    }

    public int getnVars() {
        return nVars;
    }
}
