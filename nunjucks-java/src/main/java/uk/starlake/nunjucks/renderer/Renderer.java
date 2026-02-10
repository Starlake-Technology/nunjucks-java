package uk.starlake.nunjucks.renderer;

import uk.starlake.nunjucks.exception.TemplateNotFoundException;
import uk.starlake.nunjucks.exception.TemplateRenderException;
import uk.starlake.nunjucks.filter.BuiltinFilters;
import uk.starlake.nunjucks.filter.NunjucksFilter;
import uk.starlake.nunjucks.parser.node.*;

import java.lang.reflect.Method;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

public class Renderer {

    // Cache for reflection-based property access: Class+propertyName -> Method
    private static final ConcurrentHashMap<String, Optional<Method>> PROPERTY_CACHE = new ConcurrentHashMap<>();
    // Reusable empty args list for filters with no arguments
    private static final List<Object> EMPTY_ARGS = Collections.emptyList();

    private final Map<String, NunjucksFilter> filters;
    private final Map<String, Object> globals;
    private final boolean autoescape;
    private final Function<String, TemplateNode> templateResolver;

    public Renderer(Map<String, NunjucksFilter> filters, Map<String, Object> globals,
                    boolean autoescape, Function<String, TemplateNode> templateResolver) {
        this.filters = filters;
        this.globals = globals;
        this.autoescape = autoescape;
        this.templateResolver = templateResolver;
    }

    public String render(TemplateNode template, Map<String, Object> model) {
        Context ctx = new Context(model, globals);

        if (template.getExtendsNode() != null) {
            return renderWithInheritance(template, ctx);
        }

        StringBuilder sb = new StringBuilder();
        renderNodes(template.getBody(), ctx, sb);
        return sb.toString();
    }

    private String renderWithInheritance(TemplateNode template, Context ctx) {
        // Execute non-block nodes (imports, sets, macros) from the child template
        // so they are available inside block content, matching nunjucks.js behavior
        executeNonBlockNodes(template, ctx);

        Map<String, List<Node>> childBlocks = collectBlocks(template);
        String parentName = template.getExtendsNode().getTemplateName();
        TemplateNode parentTemplate = resolveTemplate(parentName);

        // Build block chain: child blocks override parent blocks
        Map<String, List<Node>> allBlocks = new LinkedHashMap<>();
        collectBlocksRecursive(parentTemplate, allBlocks);
        allBlocks.putAll(childBlocks);

        ctx.setBlocks(allBlocks);

        if (parentTemplate.getExtendsNode() != null) {
            // Multi-level inheritance
            Map<String, List<Node>> parentBlocks = collectBlocks(parentTemplate);
            allBlocks.putAll(parentBlocks);
            allBlocks.putAll(childBlocks); // child wins
            ctx.setBlocks(allBlocks);
            return renderWithParentChain(parentTemplate, ctx, allBlocks);
        }

        StringBuilder sb = new StringBuilder();
        renderNodes(parentTemplate.getBody(), ctx, sb);
        return sb.toString();
    }

    private String renderWithParentChain(TemplateNode template, Context ctx, Map<String, List<Node>> allBlocks) {
        if (template.getExtendsNode() != null) {
            String parentName = template.getExtendsNode().getTemplateName();
            TemplateNode parentTemplate = resolveTemplate(parentName);
            Map<String, List<Node>> parentBlocks = collectBlocks(parentTemplate);
            // Existing allBlocks override parent
            for (Map.Entry<String, List<Node>> entry : parentBlocks.entrySet()) {
                allBlocks.putIfAbsent(entry.getKey(), entry.getValue());
            }
            ctx.setBlocks(allBlocks);
            return renderWithParentChain(parentTemplate, ctx, allBlocks);
        }
        StringBuilder sb = new StringBuilder();
        renderNodes(template.getBody(), ctx, sb);
        return sb.toString();
    }

    private void collectBlocksRecursive(TemplateNode template, Map<String, List<Node>> blocks) {
        for (Node node : template.getBody()) {
            if (node instanceof BlockNode) {
                blocks.put(((BlockNode) node).getName(), ((BlockNode) node).getBody());
            }
        }
    }

    private void executeNonBlockNodes(TemplateNode template, Context ctx) {
        StringBuilder dummy = new StringBuilder();
        for (Node node : template.getBody()) {
            if (node instanceof ImportNode) {
                renderImport((ImportNode) node, ctx);
            } else if (node instanceof FromImportNode) {
                renderFromImport((FromImportNode) node, ctx);
            } else if (node instanceof SetNode) {
                renderSet((SetNode) node, ctx, dummy);
            } else if (node instanceof MacroNode) {
                renderMacro((MacroNode) node, ctx);
            }
        }
    }

    private Map<String, List<Node>> collectBlocks(TemplateNode template) {
        Map<String, List<Node>> blocks = new LinkedHashMap<>();
        for (Node node : template.getBody()) {
            if (node instanceof BlockNode) {
                blocks.put(((BlockNode) node).getName(), ((BlockNode) node).getBody());
            }
        }
        return blocks;
    }

    private void renderNodes(List<Node> nodes, Context ctx, StringBuilder sb) {
        for (Node node : nodes) {
            renderNode(node, ctx, sb);
        }
    }

    private void renderNode(Node node, Context ctx, StringBuilder sb) {
        if (node instanceof TextNode) {
            sb.append(((TextNode) node).getText());
        } else if (node instanceof OutputNode) {
            renderOutput((OutputNode) node, ctx, sb);
        } else if (node instanceof IfNode) {
            renderIf((IfNode) node, ctx, sb);
        } else if (node instanceof ForNode) {
            renderFor((ForNode) node, ctx, sb);
        } else if (node instanceof BlockNode) {
            renderBlock((BlockNode) node, ctx, sb);
        } else if (node instanceof IncludeNode) {
            renderInclude((IncludeNode) node, ctx, sb);
        } else if (node instanceof SetNode) {
            renderSet((SetNode) node, ctx, sb);
        } else if (node instanceof MacroNode) {
            renderMacro((MacroNode) node, ctx);
        } else if (node instanceof CallNode) {
            renderCall((CallNode) node, ctx, sb);
        } else if (node instanceof RawNode) {
            sb.append(((RawNode) node).getContent());
        } else if (node instanceof FilterBlockNode) {
            renderFilterBlock((FilterBlockNode) node, ctx, sb);
        } else if (node instanceof ImportNode) {
            renderImport((ImportNode) node, ctx);
        } else if (node instanceof FromImportNode) {
            renderFromImport((FromImportNode) node, ctx);
        }
    }

    private void renderOutput(OutputNode node, Context ctx, StringBuilder sb) {
        Object value = evaluate(node.getExpression(), ctx);
        String output;
        if (value instanceof SafeString) {
            output = ((SafeString) value).getValue();
        } else {
            output = BuiltinFilters.toString(value);
            if (autoescape) {
                output = BuiltinFilters.escapeHtml(output);
            }
        }
        sb.append(output);
    }

    private void renderIf(IfNode node, Context ctx, StringBuilder sb) {
        if (BuiltinFilters.isTruthy(evaluate(node.getCondition(), ctx))) {
            renderNodes(node.getBody(), ctx, sb);
            return;
        }
        for (IfNode.ElifBranch elif : node.getElifBranches()) {
            if (BuiltinFilters.isTruthy(evaluate(elif.getCondition(), ctx))) {
                renderNodes(elif.getBody(), ctx, sb);
                return;
            }
        }
        if (node.getElseBody() != null && !node.getElseBody().isEmpty()) {
            renderNodes(node.getElseBody(), ctx, sb);
        }
    }

    private void renderFor(ForNode node, Context ctx, StringBuilder sb) {
        Object iterableObj = evaluate(node.getIterable(), ctx);

        // Optimized: render directly from List without wrapping in Entry objects
        if (iterableObj instanceof List) {
            renderForList((List<?>) iterableObj, node, ctx, sb);
            return;
        }

        List<Map.Entry<Object, Object>> entries = toIterable(iterableObj);
        if (entries.isEmpty()) {
            if (node.getElseBody() != null && !node.getElseBody().isEmpty()) {
                renderNodes(node.getElseBody(), ctx, sb);
            }
            return;
        }

        int length = entries.size();
        String keyName = node.getKeyName();
        LoopVar loop = new LoopVar(length);
        for (int i = 0; i < length; i++) {
            Map.Entry<Object, Object> entry = entries.get(i);
            Context loopCtx = ctx.child();
            loopCtx.set(node.getValueName(), entry.getValue());
            if (keyName != null) {
                loopCtx.set(keyName, entry.getKey());
            }
            loop.update(i);
            loopCtx.set("loop", loop);
            renderNodes(node.getBody(), loopCtx, sb);
        }
    }

    private void renderForList(List<?> list, ForNode node, Context ctx, StringBuilder sb) {
        int length = list.size();
        if (length == 0) {
            if (node.getElseBody() != null && !node.getElseBody().isEmpty()) {
                renderNodes(node.getElseBody(), ctx, sb);
            }
            return;
        }

        String keyName = node.getKeyName();
        LoopVar loop = new LoopVar(length);
        for (int i = 0; i < length; i++) {
            Context loopCtx = ctx.child();
            loopCtx.set(node.getValueName(), list.get(i));
            if (keyName != null) {
                loopCtx.set(keyName, i);
            }
            loop.update(i);
            loopCtx.set("loop", loop);
            renderNodes(node.getBody(), loopCtx, sb);
        }
    }

    @SuppressWarnings("unchecked")
    private List<Map.Entry<Object, Object>> toIterable(Object obj) {
        List<Map.Entry<Object, Object>> result = new ArrayList<>();
        if (obj instanceof List) {
            List<?> list = (List<?>) obj;
            for (int i = 0; i < list.size(); i++) {
                result.add(Map.entry(i, list.get(i)));
            }
        } else if (obj instanceof Map) {
            Map<?, ?> map = (Map<?, ?>) obj;
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                result.add(Map.entry(entry.getKey(), entry.getValue()));
            }
        } else if (obj instanceof Iterable) {
            int i = 0;
            for (Object item : (Iterable<?>) obj) {
                result.add(Map.entry(i++, item));
            }
        } else if (obj != null && obj.getClass().isArray()) {
            int len = java.lang.reflect.Array.getLength(obj);
            for (int i = 0; i < len; i++) {
                result.add(Map.entry(i, java.lang.reflect.Array.get(obj, i)));
            }
        }
        return result;
    }

    private void renderBlock(BlockNode node, Context ctx, StringBuilder sb) {
        List<Node> blockBody = ctx.getBlockBody(node.getName());
        if (blockBody != null) {
            // Store parent block for super()
            ctx.pushSuperBlock(node.getName(), node.getBody());
            renderNodes(blockBody, ctx, sb);
            ctx.popSuperBlock(node.getName());
        } else {
            renderNodes(node.getBody(), ctx, sb);
        }
    }

    private void renderInclude(IncludeNode node, Context ctx, StringBuilder sb) {
        try {
            TemplateNode included = resolveTemplate(node.getTemplateName());
            renderNodes(included.getBody(), ctx, sb);
        } catch (TemplateNotFoundException e) {
            if (!node.isIgnoreMissing()) {
                throw e;
            }
        }
    }

    private void renderSet(SetNode node, Context ctx, StringBuilder sb) {
        if (node.isBlock()) {
            StringBuilder blockSb = new StringBuilder();
            renderNodes(node.getBody(), ctx, blockSb);
            ctx.set(node.getName(), blockSb.toString());
        } else {
            ctx.set(node.getName(), evaluate(node.getValue(), ctx));
        }
    }

    private void renderMacro(MacroNode node, Context ctx) {
        ctx.set(node.getName(), new MacroDef(node, ctx));
    }

    private void renderCall(CallNode node, Context ctx, StringBuilder sb) {
        // Render the body as a caller function
        Object calleeObj = evaluate(node.getCallee(), ctx);
        if (calleeObj instanceof MacroDef) {
            MacroDef macro = (MacroDef) calleeObj;
            // Create caller function
            StringBuilder callerSb = new StringBuilder();
            renderNodes(node.getBody(), ctx, callerSb);
            String callerResult = callerSb.toString();

            Context macroCtx = macro.context.child();
            List<MacroNode.MacroArg> macroArgs = macro.node.getArgs();
            for (int i = 0; i < macroArgs.size(); i++) {
                MacroNode.MacroArg arg = macroArgs.get(i);
                if (i < node.getArguments().size()) {
                    macroCtx.set(arg.getName(), evaluate(node.getArguments().get(i), ctx));
                } else if (arg.getDefaultValue() != null) {
                    macroCtx.set(arg.getName(), evaluate(arg.getDefaultValue(), macro.context));
                }
            }
            macroCtx.set("caller", (MacroCallable) () -> callerResult);

            StringBuilder macroSb = new StringBuilder();
            renderNodes(macro.node.getBody(), macroCtx, macroSb);
            sb.append(macroSb);
        }
    }

    private void renderFilterBlock(FilterBlockNode node, Context ctx, StringBuilder sb) {
        StringBuilder bodySb = new StringBuilder();
        renderNodes(node.getBody(), ctx, bodySb);
        String bodyStr = bodySb.toString();

        NunjucksFilter filter = filters.get(node.getFilterName());
        if (filter != null) {
            List<Object> args = new ArrayList<>();
            for (Expression argExpr : node.getArguments()) {
                args.add(evaluate(argExpr, ctx));
            }
            Object result = filter.apply(bodyStr, args);
            sb.append(BuiltinFilters.toString(result));
        } else {
            sb.append(bodyStr);
        }
    }

    private void renderImport(ImportNode node, Context ctx) {
        TemplateNode imported = resolveTemplate(node.getTemplateName());
        Context importCtx = new Context(new HashMap<>(), globals);
        StringBuilder dummy = new StringBuilder();
        renderNodes(imported.getBody(), importCtx, dummy);
        // Expose macros as a namespace object
        Map<String, Object> namespace = new LinkedHashMap<>();
        for (Map.Entry<String, Object> entry : importCtx.getLocals().entrySet()) {
            if (entry.getValue() instanceof MacroDef) {
                MacroDef macroDef = (MacroDef) entry.getValue();
                namespace.put(entry.getKey(), macroDef);
            }
        }
        ctx.set(node.getAlias(), namespace);
    }

    private void renderFromImport(FromImportNode node, Context ctx) {
        TemplateNode imported = resolveTemplate(node.getTemplateName());
        Context importCtx = new Context(new HashMap<>(), globals);
        StringBuilder dummy = new StringBuilder();
        renderNodes(imported.getBody(), importCtx, dummy);
        for (Map.Entry<String, String> entry : node.getImports().entrySet()) {
            Object value = importCtx.get(entry.getKey());
            ctx.set(entry.getValue(), value);
        }
    }

    // === Expression evaluation ===

    public Object evaluate(Expression expr, Context ctx) {
        if (expr instanceof Literal) {
            return ((Literal) expr).getValue();
        } else if (expr instanceof Identifier) {
            return evaluateIdentifier((Identifier) expr, ctx);
        } else if (expr instanceof BinaryExpression) {
            return evaluateBinary((BinaryExpression) expr, ctx);
        } else if (expr instanceof UnaryExpression) {
            return evaluateUnary((UnaryExpression) expr, ctx);
        } else if (expr instanceof MemberAccess) {
            return evaluateMemberAccess((MemberAccess) expr, ctx);
        } else if (expr instanceof FunctionCall) {
            return evaluateFunctionCall((FunctionCall) expr, ctx);
        } else if (expr instanceof FilterExpression) {
            return evaluateFilter((FilterExpression) expr, ctx);
        } else if (expr instanceof ConditionalExpression) {
            return evaluateConditional((ConditionalExpression) expr, ctx);
        } else if (expr instanceof ArrayLiteral) {
            return evaluateArray((ArrayLiteral) expr, ctx);
        } else if (expr instanceof ObjectLiteral) {
            return evaluateObject((ObjectLiteral) expr, ctx);
        }
        throw new TemplateRenderException("Unknown expression type: " + expr.getClass().getSimpleName());
    }

    private Object evaluateIdentifier(Identifier id, Context ctx) {
        String name = id.getName();
        if (name.equals("super")) {
            return new SuperCallable(ctx);
        }
        return ctx.get(name);
    }

    private Object evaluateBinary(BinaryExpression expr, Context ctx) {
        String op = expr.getOperator();

        // Short-circuit for logical operators
        if (op.equals("and")) {
            Object left = evaluate(expr.getLeft(), ctx);
            if (!BuiltinFilters.isTruthy(left)) return left;
            return evaluate(expr.getRight(), ctx);
        }
        if (op.equals("or")) {
            Object left = evaluate(expr.getLeft(), ctx);
            if (BuiltinFilters.isTruthy(left)) return left;
            return evaluate(expr.getRight(), ctx);
        }

        Object left = evaluate(expr.getLeft(), ctx);
        Object right = evaluate(expr.getRight(), ctx);

        switch (op) {
            case "+":
                if (left instanceof Number && right instanceof Number) {
                    return addNumbers((Number) left, (Number) right);
                }
                return BuiltinFilters.toString(left) + BuiltinFilters.toString(right);
            case "-":
                return subtractNumbers(toNumber(left), toNumber(right));
            case "*":
                return multiplyNumbers(toNumber(left), toNumber(right));
            case "/":
                return divideNumbers(toNumber(left), toNumber(right));
            case "//":
                return Math.floor(BuiltinFilters.toDouble(left) / BuiltinFilters.toDouble(right));
            case "%":
                return BuiltinFilters.toDouble(left) % BuiltinFilters.toDouble(right);
            case "**":
                return Math.pow(BuiltinFilters.toDouble(left), BuiltinFilters.toDouble(right));
            case "~":
                return BuiltinFilters.toString(left) + BuiltinFilters.toString(right);
            case "==":
                return Objects.equals(left, right);
            case "!=":
                return !Objects.equals(left, right);
            case "<":
                return compareValues(left, right) < 0;
            case ">":
                return compareValues(left, right) > 0;
            case "<=":
                return compareValues(left, right) <= 0;
            case ">=":
                return compareValues(left, right) >= 0;
            case "in":
                return contains(right, left);
            case "not in":
                return !contains(right, left);
            default:
                throw new TemplateRenderException("Unknown operator: " + op);
        }
    }

    private Object evaluateUnary(UnaryExpression expr, Context ctx) {
        Object operand = evaluate(expr.getOperand(), ctx);
        switch (expr.getOperator()) {
            case "not":
                return !BuiltinFilters.isTruthy(operand);
            case "-":
                if (operand instanceof Long) return -((Long) operand);
                return -BuiltinFilters.toDouble(operand);
            default:
                throw new TemplateRenderException("Unknown unary operator: " + expr.getOperator());
        }
    }

    @SuppressWarnings("unchecked")
    private Object evaluateMemberAccess(MemberAccess expr, Context ctx) {
        Object obj = evaluate(expr.getObject(), ctx);
        if (obj == null) return null;

        Object property;
        if (expr.isComputed()) {
            property = evaluate(expr.getProperty(), ctx);
        } else {
            property = ((Literal) expr.getProperty()).getValue();
        }

        if (obj instanceof Map) {
            return ((Map<String, Object>) obj).get(BuiltinFilters.toString(property));
        }
        if (obj instanceof List) {
            int index = BuiltinFilters.toInt(property);
            List<?> list = (List<?>) obj;
            if (index >= 0 && index < list.size()) return list.get(index);
            return null;
        }
        if (obj instanceof String && property instanceof Number) {
            int index = ((Number) property).intValue();
            String s = (String) obj;
            if (index >= 0 && index < s.length()) return String.valueOf(s.charAt(index));
            return null;
        }
        // JavaBean property access
        return getProperty(obj, BuiltinFilters.toString(property));
    }

    private Object getProperty(Object obj, String name) {
        if (obj == null) return null;
        Class<?> clazz = obj.getClass();
        String cacheKey = clazz.getName() + '#' + name;
        Optional<Method> cached = PROPERTY_CACHE.get(cacheKey);
        if (cached != null) {
            if (cached.isPresent()) {
                try {
                    return cached.get().invoke(obj);
                } catch (Exception e) {
                    return null;
                }
            }
            // Cached as absent - try field
            try {
                return clazz.getField(name).get(obj);
            } catch (Exception e) {
                return null;
            }
        }
        // Not cached yet - resolve and cache
        String capitalized = Character.toUpperCase(name.charAt(0)) + name.substring(1);
        try {
            Method getter = clazz.getMethod("get" + capitalized);
            PROPERTY_CACHE.put(cacheKey, Optional.of(getter));
            return getter.invoke(obj);
        } catch (Exception e) {
            try {
                Method isGetter = clazz.getMethod("is" + capitalized);
                PROPERTY_CACHE.put(cacheKey, Optional.of(isGetter));
                return isGetter.invoke(obj);
            } catch (Exception e2) {
                PROPERTY_CACHE.put(cacheKey, Optional.empty());
                try {
                    return clazz.getField(name).get(obj);
                } catch (Exception e3) {
                    return null;
                }
            }
        }
    }

    private Object evaluateFunctionCall(FunctionCall expr, Context ctx) {
        Object callee = evaluate(expr.getCallee(), ctx);
        List<Expression> argExprs = expr.getArguments();
        List<Object> args;
        if (argExprs.isEmpty()) {
            args = EMPTY_ARGS;
        } else {
            args = new ArrayList<>(argExprs.size());
            for (Expression arg : argExprs) {
                args.add(evaluate(arg, ctx));
            }
        }

        if (callee instanceof MacroDef) {
            return invokeMacro((MacroDef) callee, args);
        }
        if (callee instanceof MacroCallable) {
            return ((MacroCallable) callee).call();
        }
        if (callee instanceof SuperCallable) {
            return invokeSuperBlock((SuperCallable) callee);
        }
        if (callee instanceof NunjucksFilter) {
            // Global function that acts like a filter
            return ((NunjucksFilter) callee).apply(null, args);
        }

        // Built-in global functions
        if (expr.getCallee() instanceof Identifier) {
            String name = ((Identifier) expr.getCallee()).getName();
            return callBuiltinFunction(name, args, ctx);
        }

        // Method call on map value (e.g., loop.cycle())
        if (expr.getCallee() instanceof MemberAccess) {
            MemberAccess ma = (MemberAccess) expr.getCallee();
            Object obj = evaluate(ma.getObject(), ctx);
            String methodName = BuiltinFilters.toString(
                    ma.isComputed() ? evaluate(ma.getProperty(), ctx) : ((Literal) ma.getProperty()).getValue());

            if (obj instanceof Map && methodName.equals("cycle")) {
                // loop.cycle() implementation
                Map<?, ?> loop = (Map<?, ?>) obj;
                Object index0 = loop.get("index0");
                if (index0 instanceof Number && !args.isEmpty()) {
                    int idx = ((Number) index0).intValue() % args.size();
                    return args.get(idx);
                }
            }
        }

        return null;
    }

    private SafeString invokeMacro(MacroDef macro, List<Object> args) {
        Context macroCtx = macro.context.child();
        List<MacroNode.MacroArg> macroArgs = macro.node.getArgs();
        for (int i = 0; i < macroArgs.size(); i++) {
            MacroNode.MacroArg arg = macroArgs.get(i);
            if (i < args.size()) {
                macroCtx.set(arg.getName(), args.get(i));
            } else if (arg.getDefaultValue() != null) {
                macroCtx.set(arg.getName(), evaluate(arg.getDefaultValue(), macro.context));
            } else {
                macroCtx.set(arg.getName(), "");
            }
        }
        StringBuilder sb = new StringBuilder();
        renderNodes(macro.node.getBody(), macroCtx, sb);
        return new SafeString(sb.toString());
    }

    private String invokeSuperBlock(SuperCallable superCallable) {
        Context ctx = superCallable.ctx;
        Map.Entry<String, List<Node>> superEntry = ctx.peekSuperBlock();
        if (superEntry != null) {
            StringBuilder sb = new StringBuilder();
            renderNodes(superEntry.getValue(), ctx, sb);
            return sb.toString();
        }
        return "";
    }

    private Object evaluateFilter(FilterExpression expr, Context ctx) {
        Object target = evaluate(expr.getTarget(), ctx);
        String filterName = expr.getFilterName();
        NunjucksFilter filter = filters.get(filterName);
        if (filter == null) {
            throw new TemplateRenderException("Unknown filter: " + filterName);
        }
        List<Expression> argExprs = expr.getArguments();
        if (argExprs.isEmpty()) {
            return filter.apply(target, EMPTY_ARGS);
        }
        List<Object> args = new ArrayList<>(argExprs.size());
        for (Expression arg : argExprs) {
            args.add(evaluate(arg, ctx));
        }
        return filter.apply(target, args);
    }

    private Object evaluateConditional(ConditionalExpression expr, Context ctx) {
        Object condition = evaluate(expr.getCondition(), ctx);
        if (BuiltinFilters.isTruthy(condition)) {
            return evaluate(expr.getTrueValue(), ctx);
        }
        if (expr.getFalseValue() != null) {
            return evaluate(expr.getFalseValue(), ctx);
        }
        return null;
    }

    private List<Object> evaluateArray(ArrayLiteral expr, Context ctx) {
        List<Object> result = new ArrayList<>();
        for (Expression elem : expr.getElements()) {
            result.add(evaluate(elem, ctx));
        }
        return result;
    }

    private Map<String, Object> evaluateObject(ObjectLiteral expr, Context ctx) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (int i = 0; i < expr.getKeys().size(); i++) {
            Object key = evaluate(expr.getKeys().get(i), ctx);
            Object value = evaluate(expr.getValues().get(i), ctx);
            result.put(BuiltinFilters.toString(key), value);
        }
        return result;
    }

    // === Helper methods ===

    private Object callBuiltinFunction(String name, List<Object> args, Context ctx) {
        switch (name) {
            case "range": {
                int start = 0, stop, step = 1;
                if (args.size() == 1) {
                    stop = BuiltinFilters.toInt(args.get(0));
                } else if (args.size() >= 2) {
                    start = BuiltinFilters.toInt(args.get(0));
                    stop = BuiltinFilters.toInt(args.get(1));
                    if (args.size() >= 3) step = BuiltinFilters.toInt(args.get(2));
                } else {
                    return List.of();
                }
                List<Integer> range = new ArrayList<>();
                if (step > 0) {
                    for (int i = start; i < stop; i += step) range.add(i);
                } else if (step < 0) {
                    for (int i = start; i > stop; i += step) range.add(i);
                }
                return range;
            }
            case "cycler": {
                return new CyclerObject(args);
            }
            case "joiner": {
                String sep = args.isEmpty() ? ", " : BuiltinFilters.toString(args.get(0));
                return new JoinerObject(sep);
            }
            case "super": {
                return invokeSuperBlock(new SuperCallable(ctx));
            }
            default:
                // Check globals
                Object global = globals.get(name);
                if (global instanceof NunjucksFilter) {
                    return ((NunjucksFilter) global).apply(null, args);
                }
                return null;
        }
    }

    private Number toNumber(Object v) {
        if (v instanceof Number) return (Number) v;
        return BuiltinFilters.toDouble(v);
    }

    private Object addNumbers(Number a, Number b) {
        if (a instanceof Long && b instanceof Long) return a.longValue() + b.longValue();
        return a.doubleValue() + b.doubleValue();
    }

    private Object subtractNumbers(Number a, Number b) {
        if (a instanceof Long && b instanceof Long) return a.longValue() - b.longValue();
        return a.doubleValue() - b.doubleValue();
    }

    private Object multiplyNumbers(Number a, Number b) {
        if (a instanceof Long && b instanceof Long) return a.longValue() * b.longValue();
        return a.doubleValue() * b.doubleValue();
    }

    private Object divideNumbers(Number a, Number b) {
        return a.doubleValue() / b.doubleValue();
    }

    private int compareValues(Object a, Object b) {
        if (a instanceof Number && b instanceof Number) {
            return Double.compare(((Number) a).doubleValue(), ((Number) b).doubleValue());
        }
        return BuiltinFilters.toString(a).compareTo(BuiltinFilters.toString(b));
    }

    @SuppressWarnings("unchecked")
    private boolean contains(Object container, Object value) {
        if (container instanceof String) {
            return ((String) container).contains(BuiltinFilters.toString(value));
        }
        if (container instanceof Collection) {
            return ((Collection<?>) container).contains(value);
        }
        if (container instanceof Map) {
            return ((Map<?, ?>) container).containsKey(value);
        }
        return false;
    }

    private TemplateNode resolveTemplate(String name) {
        return templateResolver.apply(name);
    }

    // === Inner types ===

    @FunctionalInterface
    public interface MacroCallable {
        String call();
    }

    public static class MacroDef {
        final MacroNode node;
        final Context context;

        MacroDef(MacroNode node, Context context) {
            this.node = node;
            this.context = context;
        }
    }

    private static class SuperCallable {
        final Context ctx;

        SuperCallable(Context ctx) {
            this.ctx = ctx;
        }
    }

    private static class CyclerObject {
        private final List<Object> items;
        private int index = 0;

        CyclerObject(List<Object> items) {
            this.items = items;
        }

        public Object next() {
            Object item = items.get(index % items.size());
            index++;
            return item;
        }

        public Object getCurrent() {
            return items.get(index % items.size());
        }

        public void reset() {
            index = 0;
        }
    }

    private static class JoinerObject {
        private final String sep;
        private boolean used = false;

        JoinerObject(String sep) {
            this.sep = sep;
        }

        @Override
        public String toString() {
            if (!used) {
                used = true;
                return "";
            }
            return sep;
        }
    }

    /**
     * Mutable loop variable object reused across for-loop iterations to avoid
     * creating a new HashMap on every iteration. Implements Map interface for
     * compatibility with member access via map.get().
     */
    static class LoopVar extends AbstractMap<String, Object> {
        private final int length;
        private int index0;

        LoopVar(int length) {
            this.length = length;
        }

        void update(int i) {
            this.index0 = i;
        }

        @Override
        public Object get(Object key) {
            if (key instanceof String) {
                switch ((String) key) {
                    case "index": return index0 + 1;
                    case "index0": return index0;
                    case "first": return index0 == 0;
                    case "last": return index0 == length - 1;
                    case "length": return length;
                    case "revindex": return length - index0;
                    case "revindex0": return length - index0 - 1;
                }
            }
            return null;
        }

        @Override
        public boolean containsKey(Object key) {
            if (key instanceof String) {
                switch ((String) key) {
                    case "index": case "index0": case "first": case "last":
                    case "length": case "revindex": case "revindex0":
                        return true;
                }
            }
            return false;
        }

        @Override
        public Set<Entry<String, Object>> entrySet() {
            // Fallback for iteration - rarely used in templates
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("index", index0 + 1);
            map.put("index0", index0);
            map.put("first", index0 == 0);
            map.put("last", index0 == length - 1);
            map.put("length", length);
            map.put("revindex", length - index0);
            map.put("revindex0", length - index0 - 1);
            return map.entrySet();
        }
    }
}
