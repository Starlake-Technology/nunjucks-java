package uk.starlake.nunjucks.renderer;

import uk.starlake.nunjucks.parser.node.Node;

import java.util.*;

public class Context {

    private static final Object SENTINEL = new Object();

    private final Map<String, Object> locals;
    private final Map<String, Object> globals;
    private final Context parent;
    private Map<String, List<Node>> blocks;
    private final Deque<Map.Entry<String, List<Node>>> superBlockStack = new ArrayDeque<>();

    public Context(Map<String, Object> model, Map<String, Object> globals) {
        this.locals = new HashMap<>(model);
        this.globals = globals;
        this.parent = null;
        this.blocks = null;
    }

    private Context(Context parent) {
        this.locals = new HashMap<>(4);
        this.globals = parent.globals;
        this.parent = parent;
        this.blocks = null;
    }

    public Context child() {
        return new Context(this);
    }

    public Object get(String name) {
        // Single lookup using sentinel to distinguish null from absent
        Object val = locals.getOrDefault(name, SENTINEL);
        if (val != SENTINEL) {
            return val;
        }
        if (parent != null) {
            return parent.get(name);
        }
        if (globals != null) {
            return globals.get(name);
        }
        return null;
    }

    public void set(String name, Object value) {
        locals.put(name, value);
    }

    public Map<String, Object> getLocals() {
        return locals;
    }

    public void setBlocks(Map<String, List<Node>> blocks) {
        this.blocks = blocks;
        if (parent != null) {
            parent.setBlocks(blocks);
        }
    }

    public List<Node> getBlockBody(String name) {
        if (blocks != null) {
            List<Node> body = blocks.get(name);
            if (body != null) return body;
        }
        if (parent != null) {
            return parent.getBlockBody(name);
        }
        return null;
    }

    public void pushSuperBlock(String name, List<Node> body) {
        superBlockStack.push(Map.entry(name, body));
        if (parent != null) {
            parent.pushSuperBlock(name, body);
        }
    }

    public void popSuperBlock(String name) {
        if (!superBlockStack.isEmpty()) {
            superBlockStack.pop();
        }
        if (parent != null) {
            parent.popSuperBlock(name);
        }
    }

    public Map.Entry<String, List<Node>> peekSuperBlock() {
        if (!superBlockStack.isEmpty()) {
            return superBlockStack.peek();
        }
        if (parent != null) {
            return parent.peekSuperBlock();
        }
        return null;
    }
}
