package rs.ac.bg.etf.pp1;

import rs.ac.bg.etf.pp1.ast.*;
import rs.etf.pp1.mj.runtime.Code;
import rs.etf.pp1.symboltable.Tab;
import rs.etf.pp1.symboltable.concepts.Obj;
import rs.etf.pp1.symboltable.concepts.Struct;

public class CodeGenerator extends VisitorAdaptor {

    private int mainPC;
    private int findAnyAdr;
    private int findAnyCharAdr;
    private Obj programObj;
    private Obj currentMethod;

    public int getMainPc() { return mainPC; }
     
    public CodeGenerator() {
        initPredeclaredMethods();
    }

    private void initPredeclaredMethods() {
        Obj ord = Tab.find("ord");
        ord.setAdr(Code.pc);
        Code.put(Code.enter); Code.put(1); Code.put(1);
        Code.put(Code.load_n); 
        Code.put(Code.exit);
        Code.put(Code.return_);

        Obj chr = Tab.find("chr");
        chr.setAdr(Code.pc);
        Code.put(Code.enter); Code.put(1); Code.put(1);
        Code.put(Code.load_n);
        Code.put(Code.exit);
        Code.put(Code.return_);

        Obj len = Tab.find("len");
        len.setAdr(Code.pc);
        Code.put(Code.enter); Code.put(1); Code.put(1);
        Code.put(Code.load_n);
        Code.put(Code.arraylength);
        Code.put(Code.exit);
        Code.put(Code.return_);

        initFindAnyMethod();
        initFindAnyCharMethod();
    }

    
    private void initFindAnyMethod() {
        findAnyAdr = Code.pc;
        Code.put(Code.enter);
        Code.put(2);
        Code.put(3);

        Code.put(Code.load_1);
        Code.put(Code.arraylength);
        Code.loadConst(1);
        Code.put(Code.sub);
        Code.put(Code.store_2);

        int loopStart = Code.pc;
        Code.put(Code.load_2);
        Code.loadConst(0);
        Code.putFalseJump(Code.ge, 0);
        int notFoundJump = Code.pc - 2;

        Code.put(Code.load_1);
        Code.put(Code.load_2);
        Code.put(Code.aload);
        Code.put(Code.load_n);
        Code.putFalseJump(Code.eq, 0);
        int continueJump = Code.pc - 2;

        Code.loadConst(1);
        Code.putJump(0);
        int endJump = Code.pc - 2;

        Code.fixup(continueJump);
        Code.put(Code.load_2);
        Code.loadConst(1);
        Code.put(Code.sub);
        Code.put(Code.store_2);
        Code.putJump(loopStart);

        Code.fixup(notFoundJump);
        Code.loadConst(0);
        Code.fixup(endJump);

        Code.put(Code.exit);
        Code.put(Code.return_);
    }

    // Same as findAny, but for char, uses baload
    private void initFindAnyCharMethod() {
        findAnyCharAdr = Code.pc;
        Code.put(Code.enter);
        Code.put(2);
        Code.put(3);

        Code.put(Code.load_1);
        Code.put(Code.arraylength);
        Code.loadConst(1);
        Code.put(Code.sub);
        Code.put(Code.store_2);

        int loopStart = Code.pc;
        Code.put(Code.load_2);
        Code.loadConst(0);
        Code.putFalseJump(Code.ge, 0);
        int notFoundJump = Code.pc - 2;

        Code.put(Code.load_1);
        Code.put(Code.load_2);
        Code.put(Code.baload);
        Code.put(Code.load_n);
        Code.putFalseJump(Code.eq, 0);
        int continueJump = Code.pc - 2;

        Code.loadConst(1);
        Code.putJump(0);
        int endJump = Code.pc - 2;

        Code.fixup(continueJump);
        Code.put(Code.load_2);
        Code.loadConst(1);
        Code.put(Code.sub);
        Code.put(Code.store_2);
        Code.putJump(loopStart);

        Code.fixup(notFoundJump);
        Code.loadConst(0);
        Code.fixup(endJump);

        Code.put(Code.exit);
        Code.put(Code.return_);
    }

    private void emitFindAnyCall(Struct elemType) {
        int target = elemType.equals(Tab.charType) ? findAnyCharAdr : findAnyAdr;
        int offset = target - Code.pc;
        Code.put(Code.call);
        Code.put2(offset);
    }

    // =========================================================================
    // Program
    // =========================================================================

    @Override
    public void visit(ProgName n) {
        programObj = Tab.find(n.getI1());
    }

    // =========================================================================
    // Method declarations
    // =========================================================================

    @Override
    public void visit(MethodName name) {
        currentMethod = name.obj;
        name.obj.setAdr(Code.pc);
        mainPC = Code.pc;
        Code.put(Code.enter);
        Code.put(name.obj.getLevel());
        Code.put(name.obj.getLocalSymbols().size());
    }

    @Override
    public void visit(MethodDecl n) {
        Code.put(Code.exit);
        Code.put(Code.return_);
    }

    // =========================================================================
    // DesignatorStatement
    // =========================================================================

    @Override
    public void visit(DesignatorStatement_assign n) {
        Code.store(n.getDesignator().obj);
    }

    @Override
    public void visit(AssignPart_findAny n) {
        Obj arr = n.getDesignatorBase().obj;
        if (arr == Tab.noObj) return;

        // Expr is already on stack: [needle]
        Code.load(arr); // [needle, arrRef]
        emitFindAnyCall(arr.getType().getElemType());
        // [0|1] ready for store in DesignatorStatement_assign
    }
    
    @Override
    public void visit(DesignatorStatement_actpars n) {
        Obj func = n.getDesignator().obj;
        int offset = func.getAdr() - Code.pc;
        Code.put(Code.call);
        Code.put2(offset);
        if (!func.getType().equals(Tab.noType))
            Code.put(Code.pop);
    }

    @Override
    public void visit(DesignatorStatement_inc n) {
        Obj obj = n.getDesignator().obj;
        if      (obj.getKind() == Obj.Elem) Code.put(Code.dup2);
        else if (obj.getKind() == Obj.Fld)  Code.put(Code.dup);
        Code.load(obj);
        Code.loadConst(1);
        Code.put(Code.add);
        Code.store(obj);
    }

    @Override
    public void visit(DesignatorStatement_dec n) {
        Obj obj = n.getDesignator().obj;
        if      (obj.getKind() == Obj.Elem) Code.put(Code.dup2);
        else if (obj.getKind() == Obj.Fld)  Code.put(Code.dup);
        Code.load(obj);
        Code.loadConst(1);
        Code.put(Code.sub);
        Code.store(obj);
    }

    // =========================================================================
    // Statements – read / print / return
    // =========================================================================

    @Override
    public void visit(Statement_read n) {
        Obj dest = n.getDesignator().obj;
        Code.put(dest.getType().equals(Tab.charType) ? Code.bread : Code.read);
        Code.store(dest);
    }
    
    @Override
    public void visit(Statement_printExpr n) {
        Struct type = n.getExpr().struct;
        Code.loadConst(0);
        Code.put(type.equals(Tab.charType) ? Code.bprint : Code.print);
    }
    
    @Override
    public void visit(Statement_printExprNumber statement_printExprNumber) {
    	if (statement_printExprNumber.getExpr().struct.getKind() == Struct.Array) {
    		//[adr]
    		Code.loadConst(statement_printExprNumber.getN2());
    		//[adr, ind]
    		if (statement_printExprNumber.getExpr().struct.getElemType().equals(Tab.charType)) {
    			Code.put(Code.baload);
    			Code.loadConst(0);
    			Code.put(Code.bprint);
    		}
    		else {
    			Code.put(Code.aload);
    			Code.loadConst(0);
    			Code.put(Code.print);
    		}
    	}
    	else {
    		Code.loadConst(0);
    		Code.put(statement_printExprNumber.getExpr().struct.equals(Tab.charType) ? Code.bprint : Code.print);
    	}
    }

    private int relopCode(Relop r) {
        if (r instanceof Relop_eq)     return Code.eq;
        if (r instanceof Relop_not)    return Code.ne;
        if (r instanceof Relop_less)   return Code.lt;
        if (r instanceof Relop_leq)    return Code.le;
        if (r instanceof Relop_bigger) return Code.gt;
        if (r instanceof Relop_beq)    return Code.ge;
        return Code.eq;
    }

    @Override
    public void visit(RelExpr_relop n) {
        Code.putFalseJump(relopCode(n.getRelop()), 0);
        int falseJump = Code.pc - 2;
        Code.loadConst(1);
        Code.putJump(0);
        int endJump = Code.pc - 2;
        Code.fixup(falseJump);
        Code.loadConst(0);
        Code.fixup(endJump);
    }

    // =========================================================================
    // Arithmetic / unary
    // =========================================================================

    @Override
    public void visit(MulExpr_more n) {
        Mulop op = n.getMulop();
        if      (op instanceof Mulop_mul) Code.put(Code.mul);
        else if (op instanceof Mulop_div) Code.put(Code.div);
        else                              Code.put(Code.rem);
    }

    @Override
    public void visit(AddExpr_more n) {
        Code.put(n.getAddop() instanceof Addop_plus ? Code.add : Code.sub);
    }

    @Override
    public void visit(UnaryExpr_un n) {
        Code.put(Code.neg);
    }

    @Override
    public void visit(UnaryExpr_fac n) {
        // factor already on stack
    }

    // =========================================================================
    // FactorChoice
    // =========================================================================

    @Override
    public void visit(FactorChoice_base n) {
        DesignatorBase base = n.getDesignatorBase();
        if (base == null || base.obj == Tab.noObj) return;
        if (n.getFactorDotSuffix() instanceof FactorDotSuffix_length) {
            Code.load(base.obj);
            Code.put(Code.arraylength);
        } else {
            Code.load(base.obj);
        }
    }

    @Override
    public void visit(FactorChoice_call n) {
        Obj func = n.getDesignatorBase().obj;
        if (func == Tab.noObj) return;
        int offset = func.getAdr() - Code.pc;
        Code.put(Code.call);
        Code.put2(offset);
    }

    @Override
    public void visit(FactorChoice_num n)  { Code.loadConst(n.getN1()); }
    @Override
    public void visit(FactorChoice_char n) { Code.loadConst(n.getC1()); }
    @Override
    public void visit(FactorChoice_bool n) { Code.loadConst(n.getB1()); }

    @Override
    public void visit(FactorChoice_newTypeExpr n) {
        Code.put(Code.newarray);
        Code.put(n.getType().struct.equals(Tab.charType) ? 0 : 1);
    }

    // =========================================================================
    // Designator – array element and length access
    // =========================================================================

    private Obj findArrayVar(String name) {
        Obj o = Tab.find(name);
        if (o != Tab.noObj) return o;
        if (programObj != null) {
            o = findInScope(programObj, name);
            if (o != Tab.noObj) return o;
        }
        if (currentMethod != null) {
            o = findInScope(currentMethod, name);
            if (o != Tab.noObj) return o;
        }
        return Tab.noObj;
    }

    private Obj findInScope(Obj scope, String name) {
        for (Obj sym : scope.getLocalSymbols()) {
            if (name.equals(sym.getName())) return sym;
        }
        return Tab.noObj;
    }

    @Override
    public void visit(DesignatorArrayStart n) {
        String arrName = null;
        SyntaxNode parent = n.getParent();
        if (parent instanceof Designator_expr) {
            arrName = ((Designator_expr) parent).getI1();
        } else if (parent instanceof DesignatorBase_expr) {
            arrName = ((DesignatorBase_expr) parent).getI1();
        }
        if (arrName == null) return;
        Obj arr = findArrayVar(arrName);
        if (arr != Tab.noObj) Code.load(arr);
    }

    // =========================================================================
    // Ternary operator
    // =========================================================================

    private int ternFalse;
    private int ternEnd;

    @Override
    public void visit(TernaryCondEnd n) {
        Code.loadConst(0);
        Code.putFalseJump(Code.ne, 0);
        ternFalse = Code.pc - 2;
    }

    @Override
    public void visit(TernaryThenEnd n) {
        Code.putJump(0);
        ternEnd = Code.pc - 2;
        Code.fixup(ternFalse);
    }

    @Override
    public void visit(Expr_ternary n) {
        Code.fixup(ternEnd);
    }
}
