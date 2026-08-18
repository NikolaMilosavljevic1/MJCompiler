package rs.ac.bg.etf.pp1;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
//import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;

import java_cup.runtime.*;

import org.apache.log4j.Logger;
import org.apache.log4j.xml.DOMConfigurator;

import rs.ac.bg.etf.pp1.ast.*;
import rs.ac.bg.etf.pp1.util.Log4JUtils;
import rs.etf.pp1.mj.runtime.Code;
import rs.etf.pp1.symboltable.*;
import rs.etf.pp1.symboltable.concepts.*;

public class Compiler {

	static {
		DOMConfigurator.configure(Log4JUtils.instance().findLoggerConfigFile());
		Log4JUtils.instance().prepareLogFile(Logger.getRootLogger());
	}
	
	public static void main(String[] args) throws Exception {
		
		Logger log = Logger.getLogger(Compiler.class);
		
		Reader br = null;
		try {
			File sourceCode = new File("test/modifTaraba.mj");
			log.info("Compiling source file: " + sourceCode.getAbsolutePath());
			
			br = new BufferedReader(new FileReader(sourceCode));
			Yylex lexer = new Yylex(br);
			
			MJParser p = new MJParser(lexer);
	        Symbol s = p.parse();  //formiranje AST
	        
	        Program prog = (Program)(s.value); 
	        
			// ispis AST
			log.info(prog.toString(""));
			log.info("=====================================================================");
				
			//inicijalizacija tabele simbola
			Tab.init();
			Struct boolType = new Struct(Struct.Bool);
			Obj boolObj = Tab.insert(Obj.Type, "bool", boolType);
			if (boolObj != Tab.noObj) {
				boolObj.setAdr(-1);
				boolObj.setLevel(-1);
			}
			List<String> meths = new ArrayList<>();
			meths.add("chr");
			meths.add("ord");
			meths.add("len");
			for (String meth: meths) {
				for (Obj fp: Tab.find(meth).getLocalSymbols())
					fp.setFpPos(1);
			}
			
			//semanticka analiza
			SemanticAnalyzer semAnalyzer = new SemanticAnalyzer();
			prog.traverseBottomUp(semAnalyzer);
			
			//ispis tabele simbola
			log.info("=====================================================================");
			Tab.dump();
			
			
			if(!p.errorDetected && semAnalyzer.passed()){
				
				File objFile = new File("test/program.obj");
				if (objFile.exists()) objFile.delete();
				
				CodeGenerator cg = new CodeGenerator();
				prog.traverseBottomUp(cg);
				Code.dataSize = semAnalyzer.getnVars(); //broj globalnih podataka
				Code.mainPc = cg.getMainPc();
				Code.write(new FileOutputStream(objFile));
				
				
				log.info("Generisanje uspesno zavrseno!");
			}else{
				log.error("Generisanje NIJE uspesno zavrseno!");
			}
			
		} 
		finally {
			if (br != null) try { br.close(); } catch (IOException e1) { log.error(e1.getMessage(), e1); }
		}
	}
	
}
