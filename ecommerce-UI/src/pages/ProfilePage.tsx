import { useEffect, useState } from 'react';
import { Navigate } from 'react-router-dom';
import { services } from '../api/services';
import { useAppStore } from '../store/useAppStore';

type UserProfile = {
  userId?: string;
  email?: string;
  firstName?: string;
  lastName?: string;
  phoneNumber?: string;
  status?: string;
  emailVerified?: boolean;
  phoneVerified?: boolean;
};

type Address = {
  addressId: string;
  fullName: string;
  phoneNumber: string;
  addressLine1: string;
  addressLine2?: string;
  city: string;
  state: string;
  postalCode: string;
  country: string;
};

export function ProfilePage() {
  const { token, email, password, setSession } = useAppStore();
  const [profile, setProfile] = useState<UserProfile | null>(null);
  const [addresses, setAddresses] = useState<Address[]>([]);
  const [showAddressManager, setShowAddressManager] = useState(false);
  const [editingAddressId, setEditingAddressId] = useState('');
  const [editingAddress, setEditingAddress] = useState<Omit<Address, 'addressId'>>({
    fullName: '',
    phoneNumber: '',
    addressLine1: '',
    addressLine2: '',
    city: '',
    state: '',
    postalCode: '',
    country: 'USA',
  });
  const [loading, setLoading] = useState(false);
  const [message, setMessage] = useState('');

  useEffect(() => {
    if (!token) return;
    void loadProfile();
  }, [token]);

  async function loadProfile() {
    setLoading(true);
    const [res, addressRes] = await Promise.all([services.user.profile(), services.user.addresses()]);
    if ((res as any)?.userId) {
      setProfile(res as UserProfile);
      setMessage('');
    } else {
      setMessage((res as any)?.message || 'Unable to load profile');
    }
    setAddresses(Array.isArray(addressRes) ? (addressRes as Address[]) : []);
    setLoading(false);
  }

  function startAddressEdit(address: Address) {
    setEditingAddressId(address.addressId);
    setEditingAddress({
      fullName: address.fullName,
      phoneNumber: address.phoneNumber,
      addressLine1: address.addressLine1,
      addressLine2: address.addressLine2 || '',
      city: address.city,
      state: address.state,
      postalCode: address.postalCode,
      country: address.country,
    });
  }

  function cancelAddressEdit() {
    setEditingAddressId('');
    setEditingAddress({
      fullName: '',
      phoneNumber: '',
      addressLine1: '',
      addressLine2: '',
      city: '',
      state: '',
      postalCode: '',
      country: 'USA',
    });
  }

  async function updateAddress() {
    if (!editingAddressId) return;
    const res = await services.user.updateAddress(editingAddressId, {
      addressType: 'SHIPPING',
      isDefault: false,
      landmark: '',
      ...editingAddress,
    });
    if ((res as any)?.addressId) {
      setMessage('Address updated.');
      cancelAddressEdit();
      await loadProfile();
      return;
    }
    setMessage((res as any)?.message || 'Unable to update address');
  }

  function logout() {
    setSession(email, password, '');
    setProfile(null);
    setMessage('Logged out');
  }

  if (!token) {
    return <Navigate to="/auth" replace />;
  }

  return (
    <div className="page">
      <section className="hero">
        <div>
          <h2>My Profile</h2>
          <p>View your account details and session status.</p>
        </div>
      </section>

      {message ? <div className="toast">{message}</div> : null}

      <section className="panel-lite profile-panel">
        <div className="profile-head">
          <h3>Personal details</h3>
          <div className="actions-row">
            <button type="button" className="ghost" onClick={loadProfile} disabled={loading}>
              {loading ? 'Refreshing...' : 'Refresh'}
            </button>
            <button type="button" onClick={logout}>Logout</button>
          </div>
        </div>

        {!profile ? <p className="hint">Loading profile...</p> : null}

        {profile ? (
          <div className="profile-grid">
            <div>
              <span className="hint">Name</span>
              <p>{`${profile.firstName || ''} ${profile.lastName || ''}`.trim() || 'N/A'}</p>
            </div>
            <div>
              <span className="hint">Email</span>
              <p>{profile.email || 'N/A'}</p>
            </div>
            <div>
              <span className="hint">Phone</span>
              <p>{profile.phoneNumber || 'N/A'}</p>
            </div>
            <div>
              <span className="hint">Status</span>
              <p>{profile.status || 'N/A'}</p>
            </div>
            <div>
              <span className="hint">Email Verified</span>
              <p>{profile.emailVerified ? 'Yes' : 'No'}</p>
            </div>
            <div>
              <span className="hint">Phone Verified</span>
              <p>{profile.phoneVerified ? 'Yes' : 'No'}</p>
            </div>
          </div>
        ) : null}
      </section>

      <section className="panel-lite profile-panel">
        <div className="profile-head">
          <h3>Addresses</h3>
          <div className="actions-row">
            <button type="button" className="ghost" onClick={() => setShowAddressManager((s) => !s)}>
              {showAddressManager ? 'Hide addresses' : 'Manage addresses'}
            </button>
          </div>
        </div>

        {!showAddressManager ? <p className="hint">Click Manage addresses to view and change addresses.</p> : null}

        {showAddressManager ? (
          <div className="address-list">
            {addresses.length === 0 ? <p className="hint">No addresses found for this user.</p> : null}
            {addresses.map((address) => (
              <article key={address.addressId} className="address-row">
                <div style={{ flex: 1 }}>
                  <strong>{address.fullName}</strong>
                  <p className="hint" style={{ marginTop: 4 }}>
                    {address.addressLine1}
                    {address.addressLine2 ? `, ${address.addressLine2}` : ''}
                    {`, ${address.city}, ${address.state} ${address.postalCode}, ${address.country}`}
                  </p>
                  <p className="hint">Phone: {address.phoneNumber}</p>
                </div>
                <div className="actions-row">
                  <button type="button" className="ghost" onClick={() => startAddressEdit(address)}>Change address</button>
                </div>
              </article>
            ))}
          </div>
        ) : null}

        {editingAddressId ? (
          <div className="address-form">
            <h4>Edit address</h4>
            <div className="grid-2">
              <input placeholder="Full name" value={editingAddress.fullName} onChange={(e) => setEditingAddress((p) => ({ ...p, fullName: e.target.value }))} />
              <input placeholder="Phone" value={editingAddress.phoneNumber} onChange={(e) => setEditingAddress((p) => ({ ...p, phoneNumber: e.target.value }))} />
              <input placeholder="Address line 1" value={editingAddress.addressLine1} onChange={(e) => setEditingAddress((p) => ({ ...p, addressLine1: e.target.value }))} />
              <input placeholder="Address line 2" value={editingAddress.addressLine2} onChange={(e) => setEditingAddress((p) => ({ ...p, addressLine2: e.target.value }))} />
              <input placeholder="City" value={editingAddress.city} onChange={(e) => setEditingAddress((p) => ({ ...p, city: e.target.value }))} />
              <input placeholder="State" value={editingAddress.state} onChange={(e) => setEditingAddress((p) => ({ ...p, state: e.target.value }))} />
              <input placeholder="Postal code" value={editingAddress.postalCode} onChange={(e) => setEditingAddress((p) => ({ ...p, postalCode: e.target.value }))} />
              <input placeholder="Country" value={editingAddress.country} onChange={(e) => setEditingAddress((p) => ({ ...p, country: e.target.value }))} />
            </div>
            <div className="actions-row">
              <button type="button" onClick={updateAddress}>Update address</button>
              <button type="button" className="ghost" onClick={cancelAddressEdit}>Cancel</button>
            </div>
          </div>
        ) : null}
      </section>
    </div>
  );
}
