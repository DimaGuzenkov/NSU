package Modifier;

public class Factory {
	public static ArrayModifier createArrayModifier() {
//		ArrayModifier t = new ArrayModifierImple();
		return new ArrayModifierImple();
	}
}
