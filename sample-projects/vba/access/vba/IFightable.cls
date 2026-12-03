VERSION 1.0 CLASS
BEGIN
  MultiUse = -1  'True
END
Attribute VB_Name = "IFightable"
Attribute VB_GlobalNameSpace = False
Attribute VB_Creatable = False
Attribute VB_PredeclaredId = False
Attribute VB_Exposed = False
Option Compare Database
Option Explicit

'@Interface

Public Function Attack(ByVal target As IFightable, ByVal roll As Integer) As Integer
End Function

Public Property Get Defense() As ArmorClass
End Property
