import { Node, type ts, type Type } from 'ts-morph'
import type { NamedType } from './types/Type.js'
import { createNamedType, isOptionalType, type TypeParsingTarget } from './createType.js'

export function getInterfaceProperties(target: TypeParsingTarget, interfaceType: Type<ts.ObjectType>): NamedType[] {
  const symbol = interfaceType.getAliasSymbol() ?? interfaceType.getSymbol()
  if (symbol == null) throw new Error(`Interface "${interfaceType.getText()}" does not have a Symbol!`)
  return interfaceType.getProperties().map((prop) => {
    const propDeclaration = prop.getDeclarations().find((declaration) => Node.isPropertySignature(declaration))
    let propType = prop.getDeclaredType()
    if (propType.isAny() || propType.isUnknown()) {
      // the interface is aliased/merged - we need to look into the actual declaration
      for (const declaration of symbol.getDeclarations()) {
        const declared = prop.getTypeAtLocation(declaration)
        if (!declared.isAny() && !declared.isUnknown()) {
          propType = declared
          break
        }
      }
    }

    const refType = createNamedType(
      target,
      prop.getName(),
      propType,
      prop.isOptional() || isOptionalType(propType),
      propDeclaration?.getTypeNode()
    )
    return refType
  })
}
