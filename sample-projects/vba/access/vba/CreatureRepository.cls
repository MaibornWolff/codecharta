VERSION 1.0 CLASS
BEGIN
  MultiUse = -1  'True
END
Attribute VB_Name = "CreatureRepository"
Attribute VB_GlobalNameSpace = False
Attribute VB_Creatable = False
Attribute VB_PredeclaredId = False
Attribute VB_Exposed = False
Option Compare Database
Option Explicit

Implements IRepository

Private mCache As Object

Private Sub Class_Initialize()
    Set mCache = CreateObject("Scripting.Dictionary")
End Sub

Private Sub IRepository_Add(ByVal key As String, ByVal item As Variant)
    Dim entity As CreatureEntity
    Set entity = item
    Set mCache(key) = entity
End Sub

Private Function IRepository_Fetch(ByVal key As String) As Variant
    If Not mCache.Exists(key) Then Set mCache(key) = Load(key)
    Set IRepository_Fetch = mCache(key)
End Function

Private Function IRepository_Exists(ByVal key As String) As Boolean
    IRepository_Exists = DCount("*", "qryCreatures", "Id = '" & key & "'") > 0
End Function

Private Function Load(ByVal key As String) As CreatureEntity
    Dim records As DAO.Recordset
    Set records = CurrentDb.OpenRecordset("qryCreatures", dbOpenSnapshot)
    records.FindFirst "Id = '" & key & "'"
    Set Load = New CreatureEntity
    Load.Id = records!Id
    Load.Name = records!Name
    Load.Kind = records!CreatureType
    Load.HitPointsMax = records!HitPointsMax
    Load.ArmorTotal = records!ArmorTotal
    records.Close
End Function
