/*
 * Yet Another UserAgent Analyzer
 * Copyright (C) 2013-2026 Niels Basjes
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package nl.basjes.parse.useragent.extraheaders.parsers;

import lombok.Getter;
import nl.basjes.parse.useragent.extraheaders.ParsedExtraHeaders.Brand;
import nl.basjes.parse.useragent.parser.ClientHintsLexer;
import nl.basjes.parse.useragent.parser.ClientHintsParser;
import nl.basjes.parse.useragent.parser.ClientHintsParser.BrandContext;
import nl.basjes.parse.useragent.parser.ClientHintsParserBaseVisitor;
import nl.basjes.parse.useragent.utils.DefaultANTLRErrorListener;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CodePointCharStream;
import org.antlr.v4.runtime.CommonTokenStream;
import org.antlr.v4.runtime.DefaultErrorStrategy;
import org.antlr.v4.runtime.InputMismatchException;
import org.antlr.v4.runtime.Parser;
import org.antlr.v4.runtime.ParserRuleContext;
import org.antlr.v4.runtime.RecognitionException;
import org.antlr.v4.runtime.Recognizer;
import org.antlr.v4.runtime.Token;

import java.util.ArrayList;

public class BrandListParser extends ClientHintsParserBaseVisitor<Void> implements DefaultANTLRErrorListener {

    public static ArrayList<Brand> parse(String inputString) {
        return new BrandListParser(inputString).getResult();
    }

    @Getter
    private final ArrayList<Brand> result;

    @SuppressWarnings("this-escape")
    public BrandListParser(String inputString) {
        result = new ArrayList<>();
        CodePointCharStream input = CharStreams.fromString(inputString);
        ClientHintsLexer lexer = new ClientHintsLexer(input);
        lexer.removeErrorListeners();
        lexer.addErrorListener(this);

        CommonTokenStream tokens = new CommonTokenStream(lexer);
        ClientHintsParser parser = new ClientHintsParser(tokens);
        parser.removeErrorListeners();
        parser.addErrorListener(this);

        // Explicitly do not recover from errors. Bad data must be dropped.
        parser.setErrorHandler(new DefaultErrorStrategy() {
            @Override
            protected Token getMissingSymbol(Parser recognizer) {
                throw new InputMismatchException(recognizer);
            }
        });

        ParserRuleContext brandVersionListContext = parser.brandList();
        visit(brandVersionListContext);
    }

    @Override
    public Void visitBrand(BrandContext ctx) {
        if (ctx.name == null || ctx.version == null) {
            return null;
        }
        String name = ctx.name.getText();
        String version = ctx.version.getText();

        result.add(new Brand(name, version));
        return null;
    }

    @Override
    public void syntaxError(Recognizer<?, ?> recognizer, Object offendingSymbol, int line, int charPositionInLine, String msg, RecognitionException e) {
        // Ignore Syntax errors. People WILL try to hack this.
    }
}
