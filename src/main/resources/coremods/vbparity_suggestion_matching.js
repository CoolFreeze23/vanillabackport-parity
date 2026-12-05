// Native 26.2 SharedSuggestionProvider.matchesSubStr also matches after '/' (MATCH_SPLITTER = anyOf("._/")).
// matchesSubStr is a static method of an interface, which a mixin cannot inject into on Mixin 0.15, so this replaces
// its body with a call to NativeSuggestions.matchesSubStr, which keeps the 1.21.1 rule when the switch is off.
// The new body has no branches, so it needs no stack map frames.
var Opcodes = Java.type('org.objectweb.asm.Opcodes');
var InsnList = Java.type('org.objectweb.asm.tree.InsnList');
var InsnNode = Java.type('org.objectweb.asm.tree.InsnNode');
var VarInsnNode = Java.type('org.objectweb.asm.tree.VarInsnNode');
var MethodInsnNode = Java.type('org.objectweb.asm.tree.MethodInsnNode');

function initializeCoreMod() {
    return {
        'vbparity_suggestion_matching': {
            'target': {
                'type': 'METHOD',
                'class': 'net.minecraft.commands.SharedSuggestionProvider',
                'methodName': 'matchesSubStr',
                'methodDesc': '(Ljava/lang/String;Ljava/lang/String;)Z'
            },
            'transformer': function (mn) {
                if ((mn.access & Opcodes.ACC_STATIC) == 0) {
                    return mn;
                }
                var list = new InsnList();
                list.add(new VarInsnNode(Opcodes.ALOAD, 0));
                list.add(new VarInsnNode(Opcodes.ALOAD, 1));
                list.add(new MethodInsnNode(Opcodes.INVOKESTATIC, 'com/coolfreeze23/vbparity/rem/command/NativeSuggestions', 'matchesSubStr',
                    '(Ljava/lang/String;Ljava/lang/String;)Z', false));
                list.add(new InsnNode(Opcodes.IRETURN));
                mn.instructions.clear();
                mn.instructions.add(list);
                mn.tryCatchBlocks.clear();
                if (mn.localVariables != null) {
                    mn.localVariables.clear();
                }
                mn.maxStack = 2;
                mn.maxLocals = 2;
                return mn;
            }
        }
    };
}
