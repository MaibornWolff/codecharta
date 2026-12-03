VERSION 1.0 CLASS
BEGIN
  MultiUse = -1  'True
END
Attribute VB_Name = "PersistedCreatures"
Attribute VB_GlobalNameSpace = False
Attribute VB_Creatable = False
Attribute VB_PredeclaredId = False
Attribute VB_Exposed = False
Option Compare Database
Option Explicit

Implements ICreatures

Private mRepository As IRepository

Private Sub Class_Initialize()
    Set mRepository = New CreatureRepository
End Sub

Private Sub ICreatures_Save(ByVal value As Creature)
    Dim entity As CreatureEntity
    Set entity = New CreatureEntity
    entity.Id = value.Id.Value
    entity.Kind = value.Kind
    entity.HitPointsMax = value.Health.Maximum
    entity.ArmorTotal = value.Defense.Total
    mRepository.Add entity.Id, entity
    Debug.Print CreatureUtil.Summary(value)
End Sub

Private Function ICreatures_FindById(ByVal id As CreatureId) As Creature
    If Not mRepository.Exists(id.Value) Then RaiseNoSuchCreature id.Value
    Set ICreatures_FindById = ToCreature(mRepository.Fetch(id.Value))
End Function

Private Function ToCreature(ByVal entity As CreatureEntity) As Creature
    Dim key As CreatureId
    Dim health As HitPoints
    Dim defense As ArmorClass
    Set key = New CreatureId
    key.Assign entity.Id
    Set health = New HitPoints
    health.Init entity.HitPointsMax
    Set defense = New ArmorClass
    defense.Init entity.ArmorTotal
    Set ToCreature = New Creature
    ToCreature.Init key, entity.Kind, health, defense
End Function
