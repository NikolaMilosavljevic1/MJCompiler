package rs.ac.bg.etf.pp1;

import java.util.ArrayList;
import java.util.List;
import java.util.Stack;

import rs.ac.bg.etf.pp1.ast.*;
import rs.etf.pp1.mj.runtime.Code;
import rs.etf.pp1.symboltable.Tab;
import rs.etf.pp1.symboltable.concepts.Obj;
import rs.etf.pp1.symboltable.concepts.Struct;

public class CodeGenerator extends VisitorAdaptor {

    private int mainPC;
    private static final int FIELD_SIZE = 4;

    public int getMainPc() { return mainPC; }
     
    public CodeGenerator() {
        initPredeclaredMethods();
    }

    private void initPredeclaredMethods() {
        Obj ord = Tab.find("ord");
        Obj chr = Tab.find("chr");
        ord.setAdr(Code.pc);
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
    }

    // =========================================================================
    // Method declarations
    // =========================================================================

    @Override
    public void visit(MethodTypeAndName_type n) {
        n.obj.setAdr(Code.pc);
        if ("main".equalsIgnoreCase(n.getI2())) mainPC = Code.pc;
        Code.put(Code.enter);
        Code.put(n.obj.getLevel());
        Code.put(n.obj.getLocalSymbols().size());
    }

    @Override
    public void visit(MethodTypeAndName_void n) {
        n.obj.setAdr(Code.pc);
        if ("main".equalsIgnoreCase(n.getI1())) mainPC = Code.pc;
        Code.put(Code.enter);
        Code.put(n.obj.getLevel());
        Code.put(n.obj.getLocalSymbols().size());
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
    public void visit(DesignatorStatement_assign_TARABA designatorStatement_assign_TARABA) {
    	int max = -999999;
    	Code.loadConst(0); // [arr, ind]
    	int loopStart = Code.pc;
    	Code.put(Code.dup2); //[arr, ind, arr, ind]
    	Code.put(Code.pop); //[arr, ind, arr]
    	Code.put(Code.dup2); //[arr, ind, arr, ind, arr]
    	Code.put(Code.arraylength); //[arr, ind, arr, ind, len];

    	Code.putFalseJump(Code.lt, 0); //[arr, ind, arr]
    	int patchAddr = Code.pc - 2;
    	Code.put(Code.pop); //[arr, ind]
    	Code.put(Code.dup2); //[arr, ind, arr, ind]
    	
    	Code.put(Code.aload); // [arr, ind, arr[ind]]
    	Code.loadConst(0);
    	Code.put(Code.print); //[arr, ind]
    	
    	Code.loadConst(1);
    	Code.put(Code.add);
    	
    	Code.putJump(loopStart);
    	Code.fixup(patchAddr);
    	
    	Code.put(Code.pop);
    	Code.put(Code.pop);
    	Code.put(Code.pop);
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

//    @Override
//    public void visit(Statement_printExpr n) {
//        Code.loadConst(0);
//        Code.put(n.getExpr().struct.equals(Tab.charType) ? Code.bprint : Code.print);
//    }
//
//    @Override
//    public void visit(Statement_printExprNumber n) {
//        Code.loadConst(n.getN2());
//        Code.put(n.getExpr().struct.equals(Tab.charType) ? Code.bprint : Code.print);
//    }
    
    @Override
    public void visit(Statement_printExpr n) {
        Struct type = n.getExpr().struct;
        
        if (type.getKind() == Struct.Array) {
            // [adrNiza]
            
            Code.loadConst(0); //[adrNiza, 0]
            int loopStart = Code.pc; // Pamtimo početak petlje
            
            Code.put(Code.dup2);   // [adrNiza, i, adrNiza, i]
            Code.put(Code.pop);    // [adrNiza, i, adrNiza]
            Code.put(Code.arraylength); // [adrNiza, i, len]
            Code.put(Code.dup2); //[adrNiza, i, len, i, len]
            Code.put(Code.pop); //[adrNiza, i, len, i]
            
            Code.putFalseJump(Code.gt, 0); 
            int patchAddr = Code.pc - 2;
            
            Code.put(Code.dup2);   // [adrNiza, i, adrNiza, i]
            if (type.getElemType() == Tab.charType) {
                Code.put(Code.baload); // Učitaj char bajt
                Code.loadConst(0);     // Širina ispisa 0
                Code.put(Code.bprint); // Štampaj char
            } else {
                Code.put(Code.aload);  // Učitaj int/bool reč
                Code.loadConst(0);     // Širina ispisa 0
                Code.put(Code.print);  // Štampaj int
            }
            
            // Inkrement indeksa i povratak na početak
            Code.loadConst(1);
            Code.put(Code.add);    // i++
            Code.putJump(loopStart);
            
            // Kraj petlje: fiksiranje skoka i čišćenje steka
            Code.fixup(patchAddr);
            Code.put(Code.pop);    // Skloni preostali indeks
            Code.put(Code.pop);    // Skloni adresu niza
        } else {
            // Standardna MicroJava print logika za proste tipove
            Code.loadConst(0);
            Code.put(type.equals(Tab.charType) ? Code.bprint : Code.print);
        }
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

    @Override
    public void visit(Statement_returnExprSemi n) {
        Code.put(Code.exit);
        Code.put(Code.return_);
    }

    @Override
    public void visit(Statement_returnSemi n) {
        Code.put(Code.exit);
        Code.put(Code.return_);
    }

    private int condDepth = 0;

    private final Stack<Integer> skipCondFact  = new Stack<>();
    private final Stack<Integer> skipCondition = new Stack<>();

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
        if (condDepth > 0) {
            Code.putFalseJump(relopCode(n.getRelop()), 0);
            skipCondFact.push(Code.pc - 2);
        } else {
            Code.putFalseJump(relopCode(n.getRelop()), 0);
            int falseJump = Code.pc - 2;
            Code.loadConst(1);
            Code.putJump(0);
            int endJump = Code.pc - 2;
            Code.fixup(falseJump);
            Code.loadConst(0);
            Code.fixup(endJump);
        }
    }

    @Override
    public void visit(RelExpr_expr n) {
        if (condDepth == 0) return;
        Code.loadConst(0);
        Code.putFalseJump(Code.ne, 0);
        skipCondFact.push(Code.pc - 2);
    }

    private void closeAndTerm() {
        if (condDepth == 0) return;
        Code.putJump(0);
        skipCondition.push(Code.pc - 2);
        while (!skipCondFact.empty())
            Code.fixup(skipCondFact.pop());
    }

    @Override public void visit(AndExpr_more n) { closeAndTerm(); }
    @Override public void visit(AndExpr_expr n)  { closeAndTerm(); }
    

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
    public void visit(UnaryExpr n) {
        if (n.getUnary() instanceof Unary_m)
            Code.put(Code.neg);
    }

    // =========================================================================
    // FactorChoice
    // =========================================================================

    @Override
    public void visit(FactorChoice_desList n) {
        Designator d = n.getDesignator();
        // Designator_length already emitted load+arraylength in its own visit
        if (d instanceof Designator_length) return;
        Code.load(d.obj);
    }

    @Override
    public void visit(FactorChoice_actPars n) {
        Obj func = n.getDesignator().obj;
        int offset = func.getAdr() - Code.pc;
        Code.put(Code.call);
        Code.put2(offset);
        // Return value stays on stack (expression context)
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

    @Override
    public void visit(FactorChoice_newType n) {
        Code.put(Code.new_);
        Code.put2(n.getType().struct.getNumberOfFields() * FIELD_SIZE);
    }

    // =========================================================================
    // Designator – array element and length access
    // =========================================================================

    @Override
    public void visit(DesignatorArrayStart n) {
        SyntaxNode parent = n.getParent();
        if (parent instanceof Designator_expr) {
            Code.load(((Designator_expr) parent).getDesignator().obj);
        }
    }

    @Override
    public void visit(Designator_length n) {
        Code.load(n.getDesignator().obj);
        Code.put(Code.arraylength);
    }

    // =========================================================================
    // Ternary operator
    // =========================================================================

    private final Stack<Integer> ternFalseStack = new Stack<>();
    private final Stack<Integer> ternEndStack   = new Stack<>();
    
    @Override
    public void visit(TernaryCondEnd n) {
        Code.loadConst(0);
        Code.putFalseJump(Code.ne, 0);   // jeq: jump if value == 0
        ternFalseStack.push(Code.pc - 2);
    }

    @Override
    public void visit(TernaryThenEnd n) {
        // End of then-branch: jump over else-branch.
        Code.putJump(0);
        ternEndStack.push(Code.pc - 2);
        // FALSE path (else-branch start) arrives here.
        Code.fixup(ternFalseStack.pop());
    }

    @Override
    public void visit(Expr_ternary n) {
        // End of else-branch: TRUE path from after-then rejoins here.
        Code.fixup(ternEndStack.pop());
    }
}