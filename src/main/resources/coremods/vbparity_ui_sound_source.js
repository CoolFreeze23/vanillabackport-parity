// Native 26.2 SoundSource.UI ("ui", after VOICE). NeoForge 21.1's SoundSource isn't an extensible enum, so
// META-INF/enumextensions.json can't add it; this appends the constant the way javac writes enum constants:
// a static final enum field, its construction in <clinit> before $VALUES is built, and one more slot in $values().
// Existing ordinals don't move. Adds nothing when the class already has a UI constant.
var Opcodes = Java.type('org.objectweb.asm.Opcodes');
var FieldNode = Java.type('org.objectweb.asm.tree.FieldNode');
var InsnList = Java.type('org.objectweb.asm.tree.InsnList');
var InsnNode = Java.type('org.objectweb.asm.tree.InsnNode');
var IntInsnNode = Java.type('org.objectweb.asm.tree.IntInsnNode');
var TypeInsnNode = Java.type('org.objectweb.asm.tree.TypeInsnNode');
var LdcInsnNode = Java.type('org.objectweb.asm.tree.LdcInsnNode');
var MethodInsnNode = Java.type('org.objectweb.asm.tree.MethodInsnNode');
var FieldInsnNode = Java.type('org.objectweb.asm.tree.FieldInsnNode');

var OWNER = 'net/minecraft/sounds/SoundSource';
var DESC = 'L' + OWNER + ';';

function pushInt(n) {
    if (n >= 0 && n <= 5) {
        return new InsnNode(Opcodes.ICONST_0 + n);
    }
    return new IntInsnNode(Opcodes.BIPUSH, n);
}

function initializeCoreMod() {
    return {
        'vbparity_ui_sound_source': {
            'target': {
                'type': 'CLASS',
                'name': 'net.minecraft.sounds.SoundSource'
            },
            'transformer': function (cn) {
                var ordinal = 0;
                for (var i = 0; i < cn.fields.size(); i++) {
                    var f = cn.fields.get(i);
                    if ((f.access & Opcodes.ACC_ENUM) != 0) {
                        if (String(f.name) === 'UI') {
                            return cn;
                        }
                        ordinal++;
                    }
                }
                var initCall = null;
                var valuesMethod = null;
                var arrayInsn = null;
                var returnInsn = null;
                for (var m = 0; m < cn.methods.size(); m++) {
                    var method = cn.methods.get(m);
                    var name = String(method.name);
                    for (var it = method.instructions.iterator(); it.hasNext();) {
                        var insn = it.next();
                        if (name === '<clinit>' && initCall == null && insn.getOpcode() == Opcodes.INVOKESTATIC
                            && String(insn.owner) === OWNER && String(insn.name) === '$values') {
                            initCall = { method: method, insn: insn };
                        } else if (name === '$values') {
                            valuesMethod = method;
                            if (arrayInsn == null && insn.getOpcode() == Opcodes.ANEWARRAY) {
                                arrayInsn = insn;
                            }
                            if (insn.getOpcode() == Opcodes.ARETURN) {
                                returnInsn = insn;
                            }
                        }
                    }
                }
                if (initCall == null || valuesMethod == null || arrayInsn == null || returnInsn == null) {
                    // Unexpected class shape: leave the enum as it is (the add-on then has no UI category).
                    return cn;
                }
                cn.fields.add(new FieldNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC | Opcodes.ACC_FINAL | Opcodes.ACC_ENUM, 'UI', DESC, null, null));
                var list = new InsnList();
                list.add(new TypeInsnNode(Opcodes.NEW, OWNER));
                list.add(new InsnNode(Opcodes.DUP));
                list.add(new LdcInsnNode('UI'));
                list.add(pushInt(ordinal));
                list.add(new LdcInsnNode('ui'));
                list.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, OWNER, '<init>', '(Ljava/lang/String;ILjava/lang/String;)V', false));
                list.add(new FieldInsnNode(Opcodes.PUTSTATIC, OWNER, 'UI', DESC));
                initCall.method.instructions.insertBefore(initCall.insn, list);
                valuesMethod.instructions.set(arrayInsn.getPrevious(), pushInt(ordinal + 1));
                var store = new InsnList();
                store.add(new InsnNode(Opcodes.DUP));
                store.add(pushInt(ordinal));
                store.add(new FieldInsnNode(Opcodes.GETSTATIC, OWNER, 'UI', DESC));
                store.add(new InsnNode(Opcodes.AASTORE));
                valuesMethod.instructions.insertBefore(returnInsn, store);
                return cn;
            }
        }
    };
}
