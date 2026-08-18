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

    private Obj currentMethod;
    private Obj mainMethod;

    private boolean returnFound = false;

    private Struct currentEnum;
    private int currentEnumValue = 0;

    private java.util.List<Struct> actualParameters = new java.util.ArrayList<>();


    private boolean isIntCompatible(Struct s) {
        return s.equals(Tab.intType) || s.getKind() == Struct.Enum;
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

    // =========================================================================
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
    // Enum declarations
    // =========================================================================

    @Override
    public void visit(EnumName enumName) {
        if (Tab.currentScope().findSymbol(enumName.getI1()) != null) {
            report_error("Enum '" + enumName.getI1() + "' je vec deklarisan", enumName);
            currentEnum = null;
        } else {
            currentEnum = new Struct(Struct.Enum);
            Tab.insert(Obj.Type, enumName.getI1(), currentEnum);
            currentEnumValue = 0;
            Tab.openScope();
        }
    }

    @Override
    public void visit(EnumDecl_val enumDecl_val) {
        if (Tab.currentScope().findSymbol(enumDecl_val.getI1()) != null) {
            report_error("Konstanta enuma '" + enumDecl_val.getI1() + "' je vec deklarisana", enumDecl_val);
            return;
        }
        for (Obj o : Tab.currentScope().values()) {
            if (o.getKind() == Obj.Con && o.getAdr() == currentEnumValue) {
                report_error("Vrednost " + currentEnumValue + " se vec koristi u enumu", enumDecl_val);
                return;
            }
        }
        Obj c = Tab.insert(Obj.Con, enumDecl_val.getI1(), currentEnum);
        c.setAdr(currentEnumValue);
        currentEnumValue++;
    }

    @Override
    public void visit(EnumDecl_assign enumDecl_assign) {
        int val = enumDecl_assign.getN2();
        if (Tab.currentScope().findSymbol(enumDecl_assign.getI1()) != null) {
            report_error("Konstanta enuma '" + enumDecl_assign.getI1() + "' je vec deklarisana", enumDecl_assign);
            return;
        }
        for (Obj o : Tab.currentScope().values()) {
            if (o.getKind() == Obj.Con && o.getAdr() == val) {
                report_error("Vrednost " + val + " se vec koristi u enumu", enumDecl_assign);
                return;
            }
        }
        Obj c = Tab.insert(Obj.Con, enumDecl_assign.getI1(), currentEnum);
        c.setAdr(val);
        currentEnumValue = val + 1;
    }

    @Override
    public void visit(EnumDeclList enumDeclList) {
        if (currentEnum != null) {
            Tab.chainLocalSymbols(currentEnum);
            Tab.closeScope();
            currentEnum = null;
        }
    }

    // =========================================================================
    // Method declarations
    // =========================================================================

    @Override
    public void visit(MethodTypeAndName_type methodTypeAndName_type) {
        String name = methodTypeAndName_type.getI2();
        if (Tab.currentScope().findSymbol(name) != null) {
            report_error("Metoda '" + name + "' je vec deklarisana u ovom opsegu", methodTypeAndName_type);
        }
        methodTypeAndName_type.obj = currentMethod = Tab.insert(Obj.Meth, name, currentType);
        returnFound = false;
        Tab.openScope();
    }

    @Override
    public void visit(MethodTypeAndName_void methodTypeAndName_void) {
        String name = methodTypeAndName_void.getI1();
        if (Tab.currentScope().findSymbol(name) != null) {
            report_error("Metoda '" + name + "' je vec deklarisana u ovom opsegu", methodTypeAndName_void);
        }
        methodTypeAndName_void.obj = currentMethod = Tab.insert(Obj.Meth, name, Tab.noType);
        returnFound = false;
        if ("main".equals(name)) {
            mainMethod = currentMethod;
        }
        Tab.openScope();
    }

    // =========================================================================
    // Formal parameters
    // =========================================================================

    @Override
    public void visit(FormPar_val formPar_val) {
        if (Tab.currentScope().findSymbol(formPar_val.getI2()) != null) {
            report_error("Formalni parametar '" + formPar_val.getI2() + "' je vec deklarisan", formPar_val);
        } else {
            Obj p = Tab.insert(Obj.Var, formPar_val.getI2(), currentType);
            p.setFpPos(currentMethod.getLevel());
            currentMethod.setLevel(currentMethod.getLevel() + 1);
        }
    }

    @Override
    public void visit(FormPar_arr formPar_arr) {
        if (Tab.currentScope().findSymbol(formPar_arr.getI2()) != null) {
            report_error("Formalni parametar '" + formPar_arr.getI2() + "' je vec deklarisan", formPar_arr);
        } else {
            Obj p = Tab.insert(Obj.Var, formPar_arr.getI2(), new Struct(Struct.Array, currentType));
            p.setFpPos(currentMethod.getLevel());
            currentMethod.setLevel(currentMethod.getLevel() + 1);
        }
    }

    @Override
    public void visit(MethodDecl methodDecl) {
        if (!currentMethod.getType().equals(Tab.noType) && !returnFound) {
            report_error("Metoda '" + currentMethod.getName() +
                         "' mora imati naredbu return sa vrednoscu", methodDecl);
        }
        Tab.chainLocalSymbols(currentMethod);
        Tab.closeScope();
        currentMethod = null;
        returnFound = false;
    }

    // =========================================================================
    // Statements
    // =========================================================================

    @Override
    public void visit(Statement_read statement_read) {
        Obj obj = statement_read.getDesignator().obj;
        if (obj.getKind() != Obj.Var && obj.getKind() != Obj.Elem && obj.getKind() != Obj.Fld) {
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
        }
    }

    @Override
    public void visit(Statement_printExpr statement_printExpr) {
        Struct t = statement_printExpr.getExpr().struct;
        if (t.getKind() != Struct.Array && !t.equals(Tab.intType) && !t.equals(Tab.charType) && !t.equals(getBoolType())) {
            report_error("Argument naredbe print mora biti tipa int, char ili bool", statement_printExpr);
        }
    }

    @Override
    public void visit(Statement_returnExprSemi statement_returnExprSemi) {
        if (currentMethod == null) {
            report_error("Naredba return se moze koristiti samo unutar metode", statement_returnExprSemi);
            return;
        }
        if (currentMethod.getType().equals(Tab.noType)) {
            report_error("Void metoda '" + currentMethod.getName() + "' ne sme vracati vrednost", statement_returnExprSemi);
            return;
        }
        if (!statement_returnExprSemi.getExpr().struct.equals(currentMethod.getType())) {
            report_error("Tip povratne vrednosti se ne poklapa sa povratnim tipom metode '" +
                         currentMethod.getName() + "'", statement_returnExprSemi);
        } else {
            returnFound = true;
        }
    }

    @Override
    public void visit(Statement_returnSemi statement_returnSemi) {
        if (currentMethod == null) {
            report_error("Naredba return se moze koristiti samo unutar metode", statement_returnSemi);
            return;
        }
        if (!currentMethod.getType().equals(Tab.noType)) {
            report_error("Non-void metoda '" + currentMethod.getName() + "' mora vracati vrednost", statement_returnSemi);
        }
    }


    //nove smene
    @Override public void visit(TernaryCondEnd ternaryCondEnd)     {}
    @Override public void visit(TernaryThenEnd ternaryThenEnd)     {}
    @Override public void visit(DesignatorArrayStart designatorArrayStart) {}


    // =========================================================================
    // DesignatorStatement
    // =========================================================================

    @Override
    public void visit(DesignatorStatement_assign designatorStatement_assign) {
        Obj dest = designatorStatement_assign.getDesignator().obj;
        if (dest.getKind() != Obj.Var && dest.getKind() != Obj.Elem && dest.getKind() != Obj.Fld) {
            report_error("Leva strana dodele mora biti promenljiva, element niza ili polje objekta", designatorStatement_assign);
            return;
        }
        Struct srcType = designatorStatement_assign.getExpr().struct;
        Struct dstType = dest.getType();

        if (!srcType.assignableTo(dstType)) {
            report_error("Tip izraza nije kompatibilan pri dodeli sa tipom odredista", designatorStatement_assign);
        }
    }

    @Override
    public void visit(DesignatorStatement_inc designatorStatement_inc) {
        Obj obj = designatorStatement_inc.getDesignator().obj;
        if (obj.getKind() != Obj.Var && obj.getKind() != Obj.Elem && obj.getKind() != Obj.Fld) {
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
        if (obj.getKind() != Obj.Var && obj.getKind() != Obj.Elem && obj.getKind() != Obj.Fld) {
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
            reportSymbolUsage(designatorStatement_actpars.getLine(), func.getName(), func);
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
    public void visit(Designator_dot designator_dot) {
        Obj base = designator_dot.getDesignator().obj;
        designator_dot.obj = Tab.noObj;

        if (base == Tab.noObj) return;

        Struct baseType = base.getType();

        if (base.getKind() == Obj.Type && baseType.getKind() == Struct.Enum) {
            Obj member = Tab.noObj;
            for (Obj m : baseType.getMembers()) {
                if (m.getName().equals(designator_dot.getI2())) {
                    member = m;
                    break;
                }
            }
            if (member == Tab.noObj) {
                report_error("Konstanta '" + designator_dot.getI2() +
                             "' ne postoji u enumu '" + base.getName() + "'", designator_dot);
            } else {
                designator_dot.obj = member;
                report_info("Pristup konstanti enuma " + base.getName() +
                            "." + member.getName(), designator_dot);
            }
        } else {
            report_error("Operator '.' se moze primeniti samo na nabrajanje", designator_dot);
        }
    }

    @Override
    public void visit(Designator_length designator_length) {
        Obj base = designator_length.getDesignator().obj;
        if (base.getType().getKind() != Struct.Array) {
            report_error("Operator .length se moze koristiti samo uz nizove", designator_length);
            designator_length.obj = Tab.noObj;
        } else {
            designator_length.obj = new Obj(Obj.Con, "length", Tab.intType);
        }
    }

    @Override
    public void visit(Designator_expr designator_expr) {
        Obj base = designator_expr.getDesignator().obj;
        if (base == Tab.noObj) {
            designator_expr.obj = Tab.noObj;
            return;
        }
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
    public void visit(FactorChoice_desList factorChoice_desList) {
        Obj obj = factorChoice_desList.getDesignator().obj;
        factorChoice_desList.struct = (obj != null) ? obj.getType() : Tab.noType;
    }

    @Override
    public void visit(FactorChoice_actPars factorChoice_actPars) {
        Obj func = factorChoice_actPars.getDesignator().obj;
        if (func == Tab.noObj || func.getKind() != Obj.Meth) {
            report_error("'" + (func != null ? func.getName() : "?") +
                         "' nije metoda ili globalna funkcija", factorChoice_actPars);
            factorChoice_actPars.struct = Tab.noType;
        } else {
            reportSymbolUsage(factorChoice_actPars.getLine(), func.getName(), func);
            checkActualParameters(func, factorChoice_actPars);
            factorChoice_actPars.struct = func.getType();
        }
        actualParameters.clear();
    }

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
    public void visit(FactorChoice_newType factorChoice_newType) {
        if (currentType.getKind() != Struct.Class) {
            report_error("Operator new (bez []) zahteva tip klase", factorChoice_newType);
            factorChoice_newType.struct = Tab.noType;
        } else {
            factorChoice_newType.struct = currentType;
        }
    }

    @Override
    public void visit(FactorChoice_newTypeExpr factorChoice_newTypeExpr) {
        if (!isIntCompatible(factorChoice_newTypeExpr.getExpr().struct)) {
            report_error("Velicina niza u new izrazu mora biti tipa int", factorChoice_newTypeExpr);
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
    public void visit(UnaryExpr unaryExpr) {
        if (unaryExpr.getUnary() instanceof Unary_m) {
            if (!isIntCompatible(unaryExpr.getFactorChoice().struct)) {
                report_error("Unarni minus se moze primeniti samo na izraz tipa int", unaryExpr);
                unaryExpr.struct = Tab.noType;
            } else {
                unaryExpr.struct = Tab.intType;
            }
        } else {
            unaryExpr.struct = unaryExpr.getFactorChoice().struct;
        }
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
    // AndExpr
    // =========================================================================

    @Override
    public void visit(AndExpr_expr andExpr_expr) {
        andExpr_expr.struct = andExpr_expr.getRelExpr().struct;
    }

    @Override
    public void visit(AndExpr_more andExpr_more) {
        if (!andExpr_more.getAndExpr().struct.equals(getBoolType()) ||
            !andExpr_more.getRelExpr().struct.equals(getBoolType())) {
            report_error("Operandi operatora && moraju biti tipa bool", andExpr_more);
        }
        andExpr_more.struct = getBoolType();
    }

    // =========================================================================
    // OrExpr
    // =========================================================================

    @Override
    public void visit(OrExpr_expr orExpr_expr) {
        orExpr_expr.struct = orExpr_expr.getAndExpr().struct;
    }

    @Override
    public void visit(OrExpr_more orExpr_more) {
        if (!orExpr_more.getOrExpr().struct.equals(getBoolType()) ||
            !orExpr_more.getAndExpr().struct.equals(getBoolType())) {
            report_error("Operandi operatora || moraju biti tipa bool", orExpr_more);
        }
        orExpr_more.struct = getBoolType();
    }

    // =========================================================================
    // Expr
    // =========================================================================

    @Override
    public void visit(Expr_cond expr_cond) {
        expr_cond.struct = expr_cond.getOrExpr().struct;
    }

    @Override
    public void visit(Expr_ternary expr_ternary) {
        if (!expr_ternary.getOrExpr().struct.equals(getBoolType())) {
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